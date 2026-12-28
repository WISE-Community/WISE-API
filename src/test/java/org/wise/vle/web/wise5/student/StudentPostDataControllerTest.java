package org.wise.vle.web.wise5.student;

import static org.easymock.EasyMock.*;

import java.sql.Timestamp;
import java.util.Arrays;

import org.easymock.EasyMockExtension;
import org.easymock.Mock;
import org.easymock.TestSubject;
import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.mock.web.MockHttpServletResponse;
import org.wise.portal.domain.group.Group;
import org.wise.portal.domain.run.Run;
import org.wise.portal.domain.workgroup.Workgroup;
import org.wise.portal.presentation.web.controllers.APIControllerTest;
import org.wise.portal.service.work.BroadcastStudentWorkService;
import org.wise.portal.spring.data.redis.MessagePublisher;
import org.wise.vle.domain.annotation.wise5.Annotation;
import org.wise.vle.domain.work.Event;
import org.wise.vle.domain.work.StudentWork;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

@ExtendWith(EasyMockExtension.class)
public class StudentPostDataControllerTest extends APIControllerTest {

  private static final String NODE_ID = "node1";
  private static final String COMPONENT_ID = "component1";
  private static final String OPEN_RESPONSE = "OpenResponse";
  private static final String DISCUSSION = "Discussion";

  @TestSubject
  private StudentPostDataController controller = new StudentPostDataController();

  @Mock
  private BroadcastStudentWorkService broadcastStudentWorkService;

  @Mock
  private MessagePublisher redisPublisher;

  @BeforeEach
  public void expectStudent1InRun1() throws Exception {
    expect(userService.retrieveUserByUsername(STUDENT_USERNAME)).andReturn(student1);
    expect(runService.retrieveById(runId1)).andReturn(run1);
    expect(workgroupService.getWorkgroupListByRunAndUser(run1, student1))
        .andReturn(Arrays.asList(workgroup1));
  }

  @Test
  public void postStudentData_NewStudentWork_IsSaved() throws Exception {
    expectStudentWorkSaved(null, OPEN_RESPONSE);
    replayAll();
    postStudentWork(studentWork(null));
    verifyAll();
  }

  @Test
  public void postStudentData_UpdateOfOwnStudentWork_IsSaved() throws Exception {
    storeStudentWork(storedStudentWork(996, run1, run1Period1, workgroup1, NODE_ID, COMPONENT_ID,
        OPEN_RESPONSE));
    expectStudentWorkSaved(996, OPEN_RESPONSE);
    replayAll();
    postStudentWork(studentWork(996));
    verifyAll();
  }

  @Test
  public void postStudentData_UpdateOfOwnStudentWorkAfterWorkgroupChangedPeriod_IsSaved()
      throws Exception {
    storeStudentWork(storedStudentWork(994, run1, run1Period2, workgroup1, NODE_ID, COMPONENT_ID,
        OPEN_RESPONSE));
    expectStudentWorkSaved(994, OPEN_RESPONSE);
    replayAll();
    postStudentWork(studentWork(994));
    verifyAll();
  }

  @Test
  public void postStudentData_UpdateOfAnotherTeamsStudentWork_IsNotSaved() throws Exception {
    storeStudentWork(storedStudentWork(999, run1, run1Period1, workgroup2, NODE_ID, COMPONENT_ID,
        OPEN_RESPONSE));
    replayAll();
    postStudentWork(studentWork(999));
    verifyAll();
  }

  @Test
  public void postStudentData_UpdateOfAnotherTeamsDiscussionPost_IsNotSaved() throws Exception {
    storeStudentWork(storedStudentWork(998, run1, run1Period1, workgroup2, NODE_ID, COMPONENT_ID,
        DISCUSSION));
    replayAll();
    postStudentWork(studentWork(998).put("componentType", DISCUSSION));
    verifyAll();
  }

  @Test
  public void postStudentData_UpdateOfAnotherRunsStudentWork_IsNotSaved() throws Exception {
    storeStudentWork(storedStudentWork(997, run2, run2Period2, workgroup1, NODE_ID, COMPONENT_ID,
        OPEN_RESPONSE));
    replayAll();
    postStudentWork(studentWork(997));
    verifyAll();
  }

  @Test
  public void postStudentData_UpdateOfOwnStudentWorkMovedToAnotherComponent_IsNotSaved()
      throws Exception {
    storeStudentWork(storedStudentWork(995, run1, run1Period1, workgroup1, "node9", "component9",
        OPEN_RESPONSE));
    replayAll();
    postStudentWork(studentWork(995));
    verifyAll();
  }

  @Test
  public void postStudentData_UpdateOfOwnEvent_IsSaved() throws Exception {
    storeEvent(70, run1, workgroup1);
    expectEventSaved(70);
    replayAll();
    postEvent(event(70));
    verifyAll();
  }

  @Test
  public void postStudentData_UpdateOfAnotherTeamsEvent_IsNotSaved() throws Exception {
    storeEvent(71, run1, workgroup2);
    replayAll();
    postEvent(event(71));
    verifyAll();
  }

  @Test
  public void postStudentData_UpdateOfEventWithoutRun_IsNotSaved() throws Exception {
    storeEvent(72, null, workgroup1);
    replayAll();
    postEvent(event(72));
    verifyAll();
  }

  @Test
  public void postStudentData_UpdateOfOwnAnnotation_IsSaved() throws Exception {
    storeAnnotation(80, workgroup1);
    expectToWorkgroupRetrieved();
    expectAnnotationSaved(80);
    replayAll();
    postAnnotation(annotation(80));
    verifyAll();
  }

  @Test
  public void postStudentData_UpdateOfTeachersAnnotationOnOwnWork_IsNotSaved() throws Exception {
    storeAnnotation(81, teacher1Run1Workgroup);
    expectToWorkgroupRetrieved();
    replayAll();
    postAnnotation(annotation(81));
    verifyAll();
  }

  private StudentWork storedStudentWork(int id, Run run, Group period, Workgroup workgroup,
      String nodeId, String componentId, String componentType) {
    StudentWork studentWork = new StudentWork();
    studentWork.setId(id);
    studentWork.setRun(run);
    studentWork.setPeriod(period);
    studentWork.setWorkgroup(workgroup);
    studentWork.setNodeId(nodeId);
    studentWork.setComponentId(componentId);
    studentWork.setComponentType(componentType);
    return studentWork;
  }

  private void storeStudentWork(StudentWork studentWork) {
    expect(vleService.getStudentWorkList(studentWork.getId(), null, null, null, null, null, null,
        null, null, null, false)).andStubReturn(Arrays.asList(studentWork));
  }

  private void storeEvent(int id, Run run, Workgroup workgroup) {
    Event event = new Event();
    event.setId(id);
    event.setRun(run);
    event.setPeriod(run1Period1);
    event.setWorkgroup(workgroup);
    event.setNodeId(NODE_ID);
    event.setComponentId(COMPONENT_ID);
    expect(vleService.getEvents(id, null, null, null, null, null, null, null, null, null, null))
        .andStubReturn(Arrays.asList(event));
  }

  private void storeAnnotation(int id, Workgroup fromWorkgroup) {
    Annotation annotation = new Annotation();
    annotation.setId(id);
    annotation.setRun(run1);
    annotation.setPeriod(run1Period1);
    annotation.setFromWorkgroup(fromWorkgroup);
    annotation.setToWorkgroup(workgroup1);
    annotation.setNodeId(NODE_ID);
    annotation.setComponentId(COMPONENT_ID);
    annotation.setType("comment");
    expect(vleService.getAnnotations(id, null, null, null, null, null, null, null, null, null,
        null)).andStubReturn(Arrays.asList(annotation));
  }

  private void expectToWorkgroupRetrieved() throws Exception {
    expect(workgroupService.retrieveById(workgroup1Id)).andReturn(workgroup1);
  }

  private void expectStudentWorkSaved(Integer id, String componentType) throws Exception {
    StudentWork saved = storedStudentWork(id == null ? 5000 : id, run1, run1Period1, workgroup1,
        NODE_ID, COMPONENT_ID, componentType);
    saved.setServerSaveTime(new Timestamp(1));
    expect(vleService.saveStudentWork(id, 1, 1, 1, null, null, null, NODE_ID, COMPONENT_ID,
        componentType, "{}", "1000")).andReturn(saved);
    broadcastStudentWorkService.broadcastToTeacher(saved);
    expectLastCall();
  }

  private void expectEventSaved(int id) throws Exception {
    Event saved = new Event();
    saved.setId(id);
    saved.setServerSaveTime(new Timestamp(1));
    expect(vleService.saveEvent(id, 1, 1, 1, NODE_ID, COMPONENT_ID, null, null, null, "x", null,
        null, null, null)).andReturn(saved);
  }

  private void expectAnnotationSaved(int id) throws Exception {
    Annotation saved = new Annotation();
    saved.setId(id);
    saved.setServerSaveTime(new Timestamp(1));
    expect(vleService.saveAnnotation(id, 1, 1, 1, 1, NODE_ID, COMPONENT_ID, null, null, null,
        "comment", "{}", null)).andReturn(saved);
  }

  private JSONObject studentWork(Integer id) throws Exception {
    return withId(new JSONObject().put("runId", 1).put("periodId", 1).put("workgroupId", 1)
        .put("nodeId", NODE_ID).put("componentId", COMPONENT_ID)
        .put("componentType", OPEN_RESPONSE).put("studentData", "{}")
        .put("clientSaveTime", "1000").put("requestToken", "token"), id);
  }

  private JSONObject event(int id) throws Exception {
    return withId(new JSONObject().put("runId", 1).put("periodId", 1).put("workgroupId", 1)
        .put("nodeId", NODE_ID).put("componentId", COMPONENT_ID).put("event", "x")
        .put("requestToken", "token"), id);
  }

  private JSONObject annotation(int id) throws Exception {
    return withId(new JSONObject().put("runId", 1).put("periodId", 1).put("fromWorkgroupId", 1)
        .put("toWorkgroupId", 1).put("nodeId", NODE_ID).put("componentId", COMPONENT_ID)
        .put("type", "comment").put("data", "{}").put("requestToken", "token"), id);
  }

  private JSONObject withId(JSONObject entry, Integer id) throws Exception {
    return id == null ? entry : entry.put("id", id);
  }

  private void postStudentWork(JSONObject entry) throws Exception {
    post(new JSONArray().put(entry), new JSONArray(), new JSONArray());
  }

  private void postEvent(JSONObject entry) throws Exception {
    post(new JSONArray(), new JSONArray().put(entry), new JSONArray());
  }

  private void postAnnotation(JSONObject entry) throws Exception {
    post(new JSONArray(), new JSONArray(), new JSONArray().put(entry));
  }

  private void post(JSONArray studentWork, JSONArray events, JSONArray annotations)
      throws Exception {
    ObjectNode body = new ObjectMapper().createObjectNode().put("runId", 1)
        .put("studentWorkList", studentWork.toString()).put("events", events.toString())
        .put("annotations", annotations.toString());
    controller.postStudentData(new MockHttpServletResponse(), body, studentAuth);
  }

  private void replayAll() {
    replay(broadcastStudentWorkService, redisPublisher, runService, userService, vleService,
        workgroupService);
  }

  private void verifyAll() {
    verify(broadcastStudentWorkService, redisPublisher, runService, userService, vleService,
        workgroupService);
  }
}
