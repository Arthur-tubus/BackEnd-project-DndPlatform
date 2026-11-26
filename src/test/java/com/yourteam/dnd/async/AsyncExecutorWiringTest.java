package com.yourteam.dnd.async;

import com.yourteam.dnd.character.CharacterResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.aop.interceptor.AsyncUncaughtExceptionHandler;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.task.TaskRejectedException;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.test.util.AopTestUtils;

import java.lang.reflect.Method;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;

/**
 * Перевіряє справжню інфраструктуру @Async на легкому Spring-контексті без Spring Boot, бази й мережі.
 * Очікування реалізовано через CountDownLatch і CyclicBarrier, а не через Thread.sleep.
 */
class AsyncExecutorWiringTest {

    private static final CharacterResponse CHARACTER = new CharacterResponse(
            1L, "Thorin", 3, 1L, "Human", 2L, "Fighter",
            16, 12, 15, 10, 11, 9, 28, "Test", "owner-1", null);

    private AnnotationConfigApplicationContext context;

    @AfterEach
    void closeContext() {
        if (context != null) {
            context.close();
        }
    }

    /** Повільний метод, який чекає, поки тест його відпустить. */
    public static class SlowProbe {

        public final CountDownLatch release = new CountDownLatch(1);
        public final CountDownLatch finished = new CountDownLatch(1);
        public volatile String threadName;

        @Async(AsyncExecutorConfig.DOMAIN_EXECUTOR)
        public void slow() throws InterruptedException {
            release.await(5, TimeUnit.SECONDS);
            threadName = Thread.currentThread().getName();
            finished.countDown();
        }
    }

    public static class FailingProbe {

        @Async(AsyncExecutorConfig.DOMAIN_EXECUTOR)
        public void boom() {
            throw new IllegalStateException("boom");
        }
    }

    /** Імітація затримки, яка завершується лише коли обидва повільні виклики дійшли до неї одночасно. */
    static class BarrierLatency extends SimulatedLatency {

        private final CyclicBarrier barrier;
        private final AtomicInteger passed = new AtomicInteger();

        BarrierLatency(int parties) {
            super(0);
            this.barrier = new CyclicBarrier(parties);
        }

        @Override
        public void pause() {
            try {
                barrier.await(5, TimeUnit.SECONDS);
                passed.incrementAndGet();
            } catch (Exception e) {
                throw new IllegalStateException("Виклики виконувались не одночасно", e);
            }
        }

        int passedBarrier() {
            return passed.get();
        }
    }

    private void start(Map<String, Object> properties, Consumer<AnnotationConfigApplicationContext> beans) {
        AnnotationConfigApplicationContext ctx = new AnnotationConfigApplicationContext();
        ctx.getEnvironment().getPropertySources().addFirst(new MapPropertySource("test", properties));
        ctx.register(AsyncExecutorConfig.class, AsyncConfig.class);
        beans.accept(ctx);
        ctx.refresh();
        context = ctx;
    }

    private static Map<String, Object> pool(int core, int max, int queue) {
        return Map.of("app.async.core-size", core, "app.async.max-size", max,
                "app.async.queue-capacity", queue, "app.async.thread-prefix", "test-async-");
    }

    @Test
    void asyncMethod_doesNotBlockCaller_andFinishesLaterOnDedicatedExecutorThread() throws Exception {
        // Arrange
        start(pool(2, 2, 5), ctx -> ctx.register(LoggingAsyncExceptionHandler.class, SlowProbe.class));
        SlowProbe probe = context.getBean(SlowProbe.class);
        SlowProbe state = AopTestUtils.getTargetObject(probe); // поля живуть у цільовому об'єкті, а не в проксі

        // Act
        probe.slow();

        // Assert: виклик повернувся, а повільний метод ще працює
        assertThat(state.finished.getCount()).isEqualTo(1);
        state.release.countDown();
        assertThat(state.finished.await(5, TimeUnit.SECONDS)).isTrue();
        assertThat(state.threadName)
                .startsWith("test-async-")
                .isNotEqualTo(Thread.currentThread().getName());
    }

    @Test
    void executorBean_hasExplicitlyConfiguredPoolQueueAndThreadPrefix() {
        // Arrange
        start(pool(2, 3, 5), ctx -> ctx.register(LoggingAsyncExceptionHandler.class));

        // Act
        ThreadPoolTaskExecutor executor =
                context.getBean(AsyncExecutorConfig.DOMAIN_EXECUTOR, ThreadPoolTaskExecutor.class);

        // Assert
        assertThat(executor.getCorePoolSize()).isEqualTo(2);
        assertThat(executor.getMaxPoolSize()).isEqualTo(3);
        assertThat(executor.getThreadPoolExecutor().getQueue().remainingCapacity()).isEqualTo(5);
        assertThat(executor.getThreadNamePrefix()).isEqualTo("test-async-");
    }

    @Test
    void twoIndependentAsyncCalls_runConcurrently_andResultsAreCombined() throws Exception {
        // Arrange
        BarrierLatency latency = new BarrierLatency(2);
        start(pool(2, 2, 5), ctx -> {
            ctx.register(LoggingAsyncExceptionHandler.class, SheetRenderer.class, LoreClient.class);
            ctx.registerBean(SimulatedLatency.class, () -> latency);
        });
        SheetRenderer renderer = context.getBean(SheetRenderer.class);
        LoreClient loreClient = context.getBean(LoreClient.class);

        // Act: обидва запущено, жодного ще не чекаємо
        CompletableFuture<byte[]> sheet = renderer.render(CHARACTER);
        CompletableFuture<String> lore = loreClient.fetchLore("Human", "Fighter");
        String combined = sheet.thenCombine(lore, (bytes, text) -> bytes.length + ":" + text)
                .get(10, TimeUnit.SECONDS);

        // Assert: бар'єр на двох учасників пройдено лише якщо обидва виклики йшли одночасно
        assertThat(latency.passedBarrier()).isEqualTo(2);
        assertThat(combined).contains("Human");
    }

    @Test
    void executorOverflow_throwsTaskRejectedException_insteadOfQueueingWorkWithoutLimit() throws Exception {
        // Arrange (один потік, черги немає)
        start(pool(1, 1, 0), ctx -> ctx.register(LoggingAsyncExceptionHandler.class, SlowProbe.class));
        SlowProbe probe = context.getBean(SlowProbe.class);
        SlowProbe state = AopTestUtils.getTargetObject(probe);
        probe.slow();

        // Act: другий виклик не вміщується
        Throwable rejected = catchThrowable(probe::slow);

        // Assert
        assertThat(rejected).isInstanceOf(TaskRejectedException.class);
        state.release.countDown();
        assertThat(state.finished.await(5, TimeUnit.SECONDS)).isTrue();
    }

    @Test
    void voidAsyncMethodThatThrows_isReportedToUncaughtExceptionHandler_andCallerIsUnaffected() {
        // Arrange
        AsyncUncaughtExceptionHandler handler = mock(AsyncUncaughtExceptionHandler.class);
        start(pool(1, 1, 5), ctx -> {
            ctx.register(FailingProbe.class);
            ctx.registerBean(AsyncUncaughtExceptionHandler.class, () -> handler);
        });
        FailingProbe probe = context.getBean(FailingProbe.class);

        // Act: виклик повертається без винятку
        probe.boom();

        // Assert
        ArgumentCaptor<Throwable> failure = ArgumentCaptor.forClass(Throwable.class);
        ArgumentCaptor<Method> method = ArgumentCaptor.forClass(Method.class);
        verify(handler, timeout(5000)).handleUncaughtException(failure.capture(), method.capture());
        assertThat(failure.getValue()).isInstanceOf(IllegalStateException.class).hasMessage("boom");
        assertThat(method.getValue().getName()).isEqualTo("boom");
    }
}
