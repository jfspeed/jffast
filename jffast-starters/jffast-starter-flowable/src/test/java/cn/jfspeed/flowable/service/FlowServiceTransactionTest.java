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
import org.flowable.engine.IdentityService;
import org.flowable.engine.ProcessEngine;
import org.flowable.engine.RepositoryService;
import org.flowable.engine.RuntimeService;
import org.flowable.engine.TaskService;
import org.flowable.common.engine.impl.history.HistoryLevel;
import org.flowable.engine.repository.Deployment;
import org.flowable.engine.runtime.ProcessInstance;
import org.flowable.spring.SpringProcessEngineConfiguration;
import org.flowable.task.api.Task;
import org.flowable.variable.api.history.HistoricVariableInstance;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.EnableTransactionManagement;

import javax.sql.DataSource;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.spy;

class FlowServiceTransactionTest {

    static final String PROCESS_KEY = "complete-transaction";
    static final String BPMN_XML = """
            <?xml version="1.0" encoding="UTF-8"?>
            <definitions xmlns="http://www.omg.org/spec/BPMN/20100524/MODEL"
                         id="complete-transaction-definitions"
                         targetNamespace="https://jffast.test/flowable">
              <process id="complete-transaction" name="complete transaction" isExecutable="true">
                <startEvent id="start"/>
                <sequenceFlow id="start-to-approval" sourceRef="start" targetRef="approval"/>
                <userTask id="approval" name="Approval"/>
                <sequenceFlow id="approval-to-end" sourceRef="approval" targetRef="end"/>
                <endEvent id="end"/>
              </process>
            </definitions>
            """;

    private AnnotationConfigApplicationContext context;
    private FlowService flowService;
    private ProcessEngine processEngine;
    private TaskService taskService;
    private RepositoryService repositoryService;
    private RuntimeService runtimeService;
    private HistoryService historyService;
    private ProcessInstance processInstance;
    private Task task;

    @BeforeEach
    void startEngine() {
        context = new AnnotationConfigApplicationContext(TestConfiguration.class);
        flowService = context.getBean(FlowService.class);
        processEngine = context.getBean(ProcessEngine.class);
        taskService = processEngine.getTaskService();
        repositoryService = processEngine.getRepositoryService();
        runtimeService = processEngine.getRuntimeService();
        historyService = processEngine.getHistoryService();
        repositoryService.createDeployment()
                .addString("complete-transaction.bpmn20.xml", BPMN_XML)
                .deploy();
        processInstance = runtimeService.startProcessInstanceByKey(PROCESS_KEY);
        task = taskService.createTaskQuery().processInstanceId(processInstance.getId()).singleResult();
        assertNotNull(task);
    }

    @AfterEach
    void stopEngine() {
        if (context != null) {
            context.close();
        }
    }

    @Test
    @DisplayName("真实引擎 complete 后抛错，评论、变量、任务与历史必须一起回滚")
    void shouldRollbackCommentAndTaskCompletionWhenCompleteFailsAfterExecution() {
        TaskService proxiedTaskService = context.getBean(TaskService.class);
        AtomicBoolean failNext = new AtomicBoolean();
        doAnswer(invocation -> {
            invocation.callRealMethod();
            if (failNext.getAndSet(false)) {
                throw new IllegalStateException("injected after real complete");
            }
            return null;
        }).when(proxiedTaskService).complete(anyString(), anyMap());
        failNext.set(true);

        assertThrows(IllegalStateException.class,
                () -> flowService.completeTask(task.getId(), "u-1", "同意", Map.of("approved", true)));

        assertNotNull(taskService.createTaskQuery().taskId(task.getId()).singleResult());
        assertTrue(taskService.getTaskComments(task.getId()).isEmpty());
        assertEquals(0, historyService.createHistoricTaskInstanceQuery()
                .processInstanceId(processInstance.getId()).finished().count());
        assertEquals(0, historyService.createHistoricVariableInstanceQuery()
                .processInstanceId(processInstance.getId()).variableName("approved").count());
    }

    @Test
    @DisplayName("真实引擎成功提交，一条评论、任务完成与变量历史同时可见")
    void shouldCommitCommentVariablesAndCompletionTogether() {
        flowService.completeTask(task.getId(), "u-1", "同意", Map.of("approved", true));

        assertNull(taskService.createTaskQuery().taskId(task.getId()).singleResult());
        assertEquals(1, taskService.getTaskComments(task.getId()).size());
        assertEquals("同意", taskService.getTaskComments(task.getId()).get(0).getFullMessage());
        assertEquals(1, historyService.createHistoricTaskInstanceQuery()
                .processInstanceId(processInstance.getId()).finished().count());
        HistoricVariableInstance variable = historyService.createHistoricVariableInstanceQuery()
                .processInstanceId(processInstance.getId()).variableName("approved").singleResult();
        assertNotNull(variable);
        assertEquals(true, variable.getValue());
    }

    @Configuration(proxyBeanMethods = false)
    @EnableTransactionManagement
    static class TestConfiguration {

        @Bean(destroyMethod = "close")
        ProcessEngine processEngine(DataSource dataSource, PlatformTransactionManager transactionManager) {
            SpringProcessEngineConfiguration configuration = new SpringProcessEngineConfiguration();
            configuration.setDataSource(dataSource);
            configuration.setTransactionManager(transactionManager);
            configuration.setDatabaseSchemaUpdate("true");
            configuration.setHistoryLevel(HistoryLevel.FULL);
            return configuration.buildProcessEngine();
        }

        @Bean
        DataSource dataSource() {
            return new DriverManagerDataSource(
                    "jdbc:h2:mem:flow-" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1", "sa", "");
        }

        @Bean
        PlatformTransactionManager transactionManager(DataSource dataSource) {
            return new DataSourceTransactionManager(dataSource);
        }

        @Bean
        FlowService flowService(RepositoryService repositoryService,
                                RuntimeService runtimeService,
                                TaskService taskService,
                                HistoryService historyService,
                                IdentityService identityService) {
            return new FlowService(repositoryService, runtimeService, taskService, historyService, identityService);
        }

        @Bean
        TaskService taskService(ProcessEngine processEngine) {
            return spy(processEngine.getTaskService());
        }

        @Bean
        RepositoryService repositoryService(ProcessEngine processEngine) {
            return processEngine.getRepositoryService();
        }

        @Bean
        RuntimeService runtimeService(ProcessEngine processEngine) {
            return processEngine.getRuntimeService();
        }

        @Bean
        HistoryService historyService(ProcessEngine processEngine) {
            return processEngine.getHistoryService();
        }

        @Bean
        IdentityService identityService(ProcessEngine processEngine) {
            return processEngine.getIdentityService();
        }
    }
}
