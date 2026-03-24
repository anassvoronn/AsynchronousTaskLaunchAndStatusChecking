package org.nastya.controller;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.nastya.config.ExecutorConfig;
import org.nastya.enums.TaskStatus;
import org.nastya.repository.TaskRegistry;
import org.nastya.service.TaskService;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

import static org.awaitility.Awaitility.await;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.standaloneSetup;

@MockitoSettings(strictness = Strictness.WARN)
public class TaskControllerTest {
    private MockMvc mockMvc;
    private ThreadPoolExecutor executor;

    @BeforeEach
    void setUp() {
        executor = new ExecutorConfig().executorService();
        TaskRegistry registry = new TaskRegistry();
        TaskService service = new TaskService(executor, registry);
        mockMvc = standaloneSetup(new TaskController(service)).build();
    }

    @Test
    public void createTask() throws Exception {
        mockMvc.perform(
                        post("/tasks")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {
                                          "durationSeconds": 30
                                        }
                                        """)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.taskId").isString())
                .andExpect(jsonPath("$.taskId").isNotEmpty());
    }

    @Test
    public void getTask() throws Exception {
        String response = mockMvc.perform(
                        post("/tasks")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {
                                          "durationSeconds": 30
                                        }
                                        """)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.taskId").isString())
                .andExpect(jsonPath("$.taskId").isNotEmpty())
                .andReturn()
                .getResponse()
                .getContentAsString();

        String taskId = JsonPath.read(response, "$.taskId");

        executor.shutdown();
        executor.awaitTermination(1, TimeUnit.SECONDS);

        mockMvc.perform(
                        get("/tasks/" + taskId)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.taskId").value(taskId))
                .andExpect(jsonPath("$.status").value(TaskStatus.RUNNING.name()))
                .andExpect(jsonPath("$.durationSeconds").value(30))
                .andExpect(jsonPath("$.createdAt").isNumber())
                .andExpect(jsonPath("$.createdAt").isNotEmpty())
                .andExpect(jsonPath("$.startedAt").isNumber())
                .andExpect(jsonPath("$.startedAt").isNotEmpty())
                .andExpect(jsonPath("$.finishedAt").isEmpty());
    }

    @Test
    public void getAllTasks() throws Exception {
        String response = mockMvc.perform(
                        post("/tasks")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {
                                          "durationSeconds": 30
                                        }
                                        """)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.taskId").isString())
                .andExpect(jsonPath("$.taskId").isNotEmpty())
                .andReturn()
                .getResponse()
                .getContentAsString();

        executor.shutdown();
        executor.awaitTermination(1, TimeUnit.SECONDS);

        String taskId = JsonPath.read(response, "$.taskId");

        mockMvc.perform(get("/tasks"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].taskId").value(taskId))
                .andExpect(jsonPath("$[0].status").value(TaskStatus.RUNNING.name()))
                .andExpect(jsonPath("$[0].durationSeconds").value(30))
                .andExpect(jsonPath("$[0].createdAt").isNumber())
                .andExpect(jsonPath("$[0].createdAt").isNotEmpty())
                .andExpect(jsonPath("$[0].startedAt").isNumber())
                .andExpect(jsonPath("$[0].startedAt").isNotEmpty())
                .andExpect(jsonPath("$[0].finishedAt").isEmpty());
    }

    @Test
    public void getAllTasks_whenEmptyTasksList() throws Exception {
        mockMvc.perform(get("/tasks"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$").isEmpty());
    }

    @Test
    public void createTask_whenInvalidBody() throws Exception {
        mockMvc.perform(
                        post("/tasks")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {
                                          "durationSeconds": -5
                                        }
                                        """)
                )
                .andExpect(status().isBadRequest());
    }

    @Test
    public void getAllTasks_whenTaskHasOneFailed() throws Exception {
        String response = mockMvc.perform(
                        post("/tasks")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {
                                          "durationSeconds": 30
                                        }
                                        """)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.taskId").isString())
                .andExpect(jsonPath("$.taskId").isNotEmpty())
                .andReturn()
                .getResponse()
                .getContentAsString();

        String taskId = JsonPath.read(response, "$.taskId");

        executor.shutdownNow();
        executor.awaitTermination(2, TimeUnit.SECONDS);

        mockMvc.perform(get("/tasks"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$").isNotEmpty())
                .andExpect(jsonPath("$[0].taskId").value(taskId))
                .andExpect(jsonPath("$[0].status").value(TaskStatus.FAILED.name()))
                .andExpect(jsonPath("$[0].durationSeconds").value(30))
                .andExpect(jsonPath("$[0].createdAt").isNumber())
                .andExpect(jsonPath("$[0].createdAt").isNotEmpty())
                .andExpect(jsonPath("$[0].startedAt").isNumber())
                .andExpect(jsonPath("$[0].startedAt").isNotEmpty())
                .andExpect(jsonPath("$[0].finishedAt").isNotEmpty())
                .andExpect(jsonPath("$[0].finishedAt").isNumber());

    }

    @Test
    public void taskShouldBeFinished() throws Exception {

        String response = mockMvc.perform(
                        post("/tasks")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {
                                          "durationSeconds": 1
                                        }
                                        """)
                )
                .andReturn()
                .getResponse()
                .getContentAsString();

        String taskId = JsonPath.read(response, "$.taskId");

        await()
                .atMost(3, TimeUnit.SECONDS)
                .untilAsserted(() ->
                        mockMvc.perform(get("/tasks/" + taskId))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.status").value(TaskStatus.SUCCESS.name()))
                                .andExpect(jsonPath("$.finishedAt").isNotEmpty())
                );
    }

    @Test
    public void getAllTasks_withDifferentStatuses() throws Exception {
        String response1 = mockMvc.perform(post("/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "durationSeconds": 1
                                }
                                """))
                .andReturn()
                .getResponse()
                .getContentAsString();

        String response2 = mockMvc.perform(post("/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "durationSeconds": 30
                                }
                                """))
                .andReturn()
                .getResponse()
                .getContentAsString();

        String taskId1 = JsonPath.read(response1, "$.taskId");
        String taskId2 = JsonPath.read(response2, "$.taskId");

        executor.shutdown();
        executor.awaitTermination(2, TimeUnit.MILLISECONDS);

        String response = mockMvc.perform(get("/tasks"))
                .andReturn()
                .getResponse()
                .getContentAsString();

        List<String> ids = JsonPath.read(response, "$[*].taskId");

        assertTrue(ids.contains(taskId1));
        assertTrue(ids.contains(taskId2));
    }

    @Test
    public void cancelAll_TwoTasks() throws Exception {
        String response1 = mockMvc.perform(
                        post("/tasks")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {
                                          "durationSeconds": 30
                                        }
                                        """)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.taskId").isString())
                .andExpect(jsonPath("$.taskId").isNotEmpty())
                .andReturn()
                .getResponse()
                .getContentAsString();

        String response2 = mockMvc.perform(
                        post("/tasks")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {
                                          "durationSeconds": 30
                                        }
                                        """)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.taskId").isString())
                .andExpect(jsonPath("$.taskId").isNotEmpty())
                .andReturn()
                .getResponse()
                .getContentAsString();

        mockMvc.perform(get("/tasks"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$").isNotEmpty());

        String taskId1 = JsonPath.read(response1, "$.taskId");
        String taskId2 = JsonPath.read(response2, "$.taskId");

        mockMvc.perform(post("/tasks/cancel"))
                .andExpect(status().isOk());

        String response = mockMvc.perform(get("/tasks"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(2))
                .andReturn()
                .getResponse()
                .getContentAsString();

        List<String> ids = JsonPath.read(response, "$[*].taskId");

        assertTrue(ids.contains(taskId1));
        assertTrue(ids.contains(taskId2));
    }

    @Test
    public void cancelAll_whenNoTasks() throws Exception {
        mockMvc.perform(post("/tasks/cancel"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/tasks"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
    }


    @Test
    public void cancelAll_OneTasks() throws Exception {
        String response = mockMvc.perform(
                        post("/tasks")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {
                                          "durationSeconds": 5
                                        }
                                        """)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.taskId").isString())
                .andExpect(jsonPath("$.taskId").isNotEmpty())
                .andReturn()
                .getResponse()
                .getContentAsString();

        String taskId = JsonPath.read(response, "$.taskId");

        mockMvc.perform(get("/tasks"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        mockMvc.perform(post("/tasks/cancel"))
                .andExpect(status().isOk());

        await()
                .pollInterval(10, TimeUnit.MILLISECONDS)
                .atMost(10, TimeUnit.SECONDS)
                .untilAsserted(() -> {
                            mockMvc.perform(get("/tasks"))
                                    .andExpect(status().isOk())
                                    .andExpect(jsonPath("$.length()").value(1));
                            mockMvc.perform(get("/tasks"))
                                    .andExpect(status().isOk())
                                    .andExpect(jsonPath("$.length()").value(1))
                                    .andExpect(jsonPath("$[0].taskId").value(taskId))
                                    .andExpect(jsonPath("$[0].status").value(TaskStatus.CANCELLED.name()))
                                    .andExpect(jsonPath("$[0].durationSeconds").value(5))
                                    .andExpect(jsonPath("$[0].createdAt").isNumber())
                                    .andExpect(jsonPath("$[0].startedAt").isNumber())
                                    .andExpect(jsonPath("$[0].finishedAt").isNumber());
                        }
                );
    }

    @Test
    public void notCancelFinishedTasks() throws Exception {
        String response = mockMvc.perform(post("/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "durationSeconds": 30
                                }
                                """))
                .andReturn()
                .getResponse()
                .getContentAsString();

        String taskId = JsonPath.read(response, "$.taskId");

        mockMvc.perform(post("/tasks/cancel"))
                .andExpect(status().isOk());

        await()
                .atMost(3, TimeUnit.SECONDS)
                .untilAsserted(() ->
                        mockMvc.perform(get("/tasks/" + taskId))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.status").value("CANCELLED"))
                );
    }

    @Test
    public void deleteAll_OneTasks() throws Exception {
        mockMvc.perform(post("/tasks")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "durationSeconds": 30
                        }
                        """));

        mockMvc.perform(get("/tasks"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$").isNotEmpty());

        mockMvc.perform(delete("/tasks"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/tasks"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$").isEmpty());
    }

    @Test
    public void deleteAll_whenNoTasks() throws Exception {
        mockMvc.perform(delete("/tasks"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/tasks"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
    }

    @Test
    public void deleteAll_TwoTasks() throws Exception {
        mockMvc.perform(
                post("/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "durationSeconds": 30
                                }
                                """)
        );

        mockMvc.perform(
                post("/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "durationSeconds": 30
                                }
                                """)
        );

        mockMvc.perform(get("/tasks"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$").isNotEmpty());

        mockMvc.perform(delete("/tasks"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/tasks"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$").isEmpty());
    }
}
