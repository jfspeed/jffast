/*
 * Copyright 2024-2026 jffast
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package cn.jfspeed.flowable.service;

import org.flowable.engine.HistoryService;
import org.flowable.engine.ProcessEngine;
import org.flowable.engine.RepositoryService;
import org.flowable.engine.RuntimeService;
import org.flowable.engine.TaskService;
import org.flowable.engine.runtime.ProcessInstance;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FlowServiceConcurrentCompleteTest {

    private AnnotationConfigApplicationContext context;
    private FlowService flowService;
    private TaskService taskService;
    private HistoryService historyService;
    private ProcessInstance processInstance;
    private String taskId;

    @BeforeEach
    void startEngine() {
        context = new AnnotationConfigApplicationContext(FlowServiceTransactionTest.TestConfiguration.class);
        flowService = context.getBean(FlowService.class);
        ProcessEngine processEngine = context.getBean(ProcessEngine.class);
        taskService = processEngine.getTaskService();
        historyService = processEngine.getHistoryService();
        RepositoryService repositoryService = processEngine.getRepositoryService();
        RuntimeService runtimeService = processEngine.getRuntimeService();
        repositoryService.createDeployment()
                .addString("complete-concurrent.bpmn20.xml", FlowServiceTransactionTest.BPMN_XML)
                .deploy();
        processInstance = runtimeService.startProcessInstanceByKey(FlowServiceTransactionTest.PROCESS_KEY);
        taskId = taskService.createTaskQuery().processInstanceId(processInstance.getId()).singleResult().getId();
    }

    @AfterEach
    void stopEngine() {
        if (context != null) {
            context.close();
        }
    }

    @Test
    @DisplayName("8 线程经 Spring 代理并发完成同一任务，仅一个胜者且只落一条评论")
    void shouldCommitOnlyWinnerUnderConcurrentCompletion() throws Exception {
        int threadCount = 8;
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        CountDownLatch ready = new CountDownLatch(threadCount);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger successes = new AtomicInteger();
        List<Future<Boolean>> futures = new ArrayList<>();
        try {
            for (int i = 0; i < threadCount; i++) {
                futures.add(executor.submit(() -> {
                    ready.countDown();
                    assertTrue(start.await(30, TimeUnit.SECONDS));
                    try {
                        flowService.completeTask(taskId, "u-1", "并发同意", null);
                        successes.incrementAndGet();
                        return true;
                    } catch (RuntimeException expected) {
                        return false;
                    }
                }));
            }
            assertTrue(ready.await(30, TimeUnit.SECONDS));
            start.countDown();
            for (Future<Boolean> future : futures) {
                assertNotNull(future.get(60, TimeUnit.SECONDS));
            }
        } finally {
            start.countDown();
            executor.shutdownNow();
            assertTrue(executor.awaitTermination(30, TimeUnit.SECONDS));
        }

        assertEquals(1, successes.get());
        assertNull(taskService.createTaskQuery().taskId(taskId).singleResult());
        assertEquals(1, taskService.getTaskComments(taskId).size());
        assertEquals(1, historyService.createHistoricTaskInstanceQuery()
                .processInstanceId(processInstance.getId()).finished().count());
        assertNotNull(historyService.createHistoricProcessInstanceQuery()
                .processInstanceId(processInstance.getId()).singleResult().getEndTime());
    }
}
