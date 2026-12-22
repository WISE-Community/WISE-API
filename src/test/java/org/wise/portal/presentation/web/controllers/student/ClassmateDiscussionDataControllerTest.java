package org.wise.portal.presentation.web.controllers.student;

import static org.easymock.EasyMock.*;
import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.stream.Collectors;

import org.easymock.EasyMockExtension;
import org.easymock.TestSubject;
import org.json.JSONException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.security.access.AccessDeniedException;
import org.wise.portal.dao.ObjectNotFoundException;
import org.wise.vle.domain.annotation.wise5.Annotation;
import org.wise.vle.domain.work.StudentWork;

@ExtendWith(EasyMockExtension.class)
public class ClassmateDiscussionDataControllerTest extends AbstractClassmateDataControllerTest {

  @TestSubject
  private ClassmateDiscussionDataController controller = new ClassmateDiscussionDataController();

  @Test
  public void getClassmateDiscussionWork_NotInRun_ThrowException()
      throws NoSuchMethodException, ObjectNotFoundException {
    setupStudent2NotInRunAndNotInPeriod();
    replayAll();
    assertThrows(AccessDeniedException.class, () -> controller
        .getClassmateDiscussionWork(studentAuth2, run3, run3Period4Id, NODE_ID1, COMPONENT_ID1));
    verifyAll();
  }

  @Test
  public void getClassmateDiscussionWork_NotInPeriod_ThrowException()
      throws NoSuchMethodException, ObjectNotFoundException {
    setupStudent2InRunButNotInPeriod();
    replayAll();
    assertThrows(AccessDeniedException.class, () -> controller
        .getClassmateDiscussionWork(studentAuth2, run1, run1Period2Id, NODE_ID1, COMPONENT_ID1));
    verifyAll();
  }

  @Test
  public void getClassmateDiscussionWork_NotDiscussionComponent_ThrowException()
      throws IOException, NoSuchMethodException, ObjectNotFoundException {
    setupStudent1InRunAndInPeriod();
    expectComponentType(OPEN_RESPONSE_TYPE);
    replayAll();
    assertThrows(AccessDeniedException.class, () -> controller
        .getClassmateDiscussionWork(studentAuth, run1, run1Period1Id, NODE_ID1, COMPONENT_ID1));
    verifyAll();
  }

  @Test
  public void getClassmateDiscussionWork_ComponentNotInProject_ThrowException()
      throws IOException, NoSuchMethodException, ObjectNotFoundException {
    setupStudent1InRunAndInPeriod();
    expectComponentType(controller.DISCUSSION_TYPE);
    replayAll();
    assertThrows(AccessDeniedException.class, () -> controller
        .getClassmateDiscussionWork(studentAuth, run1, run1Period1Id, NODE_ID1, "null"));
    verifyAll();
  }

  @Test
  public void getClassmateDiscussionAnnotations_NodeNotInProject_ThrowException()
      throws IOException, NoSuchMethodException, ObjectNotFoundException {
    setupStudent1InRunAndInPeriod();
    expectComponentType(controller.DISCUSSION_TYPE);
    replayAll();
    assertThrows(AccessDeniedException.class, () -> controller
        .getClassmateDiscussionAnnotations(studentAuth, run1, run1Period1Id, OTHER_NODE_ID,
            COMPONENT_ID1));
    verifyAll();
  }

  @Test
  public void getClassmateDiscussionWork_Student_ReturnSubmittedPosts()
      throws IOException, JSONException, NoSuchMethodException, ObjectNotFoundException {
    setupStudent1InRunAndInPeriod();
    expectComponentType(controller.DISCUSSION_TYPE);
    expectStudentWork(Arrays.asList(post(1, true), post(2, false), post(3, true)));
    expectFlags(Arrays.asList(1, 3), new ArrayList<>());
    replayAll();
    assertEquals(Arrays.asList(1, 3), ids(controller.getClassmateDiscussionWork(studentAuth, run1,
        run1Period1Id, NODE_ID1, COMPONENT_ID1)));
    verifyAll();
  }

  @Test
  public void getClassmateDiscussionWork_Student_DoNotReturnHiddenPosts()
      throws IOException, JSONException, NoSuchMethodException, ObjectNotFoundException {
    setupStudent1InRunAndInPeriod();
    expectComponentType(controller.DISCUSSION_TYPE);
    StudentWork hidden = post(1, true);
    StudentWork hiddenThenRestored = post(2, true);
    StudentWork notFlagged = post(3, true);
    StudentWork restoredThenHidden = post(4, true);
    expectStudentWork(Arrays.asList(hidden, hiddenThenRestored, notFlagged, restoredThenHidden));
    expectFlags(Arrays.asList(1, 2, 3, 4),
        Arrays.asList(flag(hidden, "Delete", 1, 1), flag(hiddenThenRestored, "Undo Delete", 2, 3),
            flag(hiddenThenRestored, "Delete", 3, 2), flag(restoredThenHidden, "Delete", 4, 5),
            flag(restoredThenHidden, "Undo Delete", 5, 4)));
    replayAll();
    assertEquals(Arrays.asList(2, 3), ids(controller.getClassmateDiscussionWork(studentAuth, run1,
        run1Period1Id, NODE_ID1, COMPONENT_ID1)));
    verifyAll();
  }

  @Test
  public void getClassmateDiscussionWork_Student_FlagSavedUnderAnotherComponent_DoNotReturnPost()
      throws IOException, JSONException, NoSuchMethodException, ObjectNotFoundException {
    setupStudent1InRunAndInPeriod();
    expectComponentType(controller.DISCUSSION_TYPE);
    StudentWork post = post(1, true);
    expectStudentWork(Arrays.asList(post, post(2, true)));
    Annotation flag = flag(post, "Delete", 1, 1);
    flag.setNodeId(OTHER_NODE_ID);
    flag.setComponentId(OTHER_COMPONENT_ID);
    expectFlags(Arrays.asList(1, 2), Arrays.asList(flag));
    replayAll();
    assertEquals(Arrays.asList(2), ids(controller.getClassmateDiscussionWork(studentAuth, run1,
        run1Period1Id, NODE_ID1, COMPONENT_ID1)));
    verifyAll();
  }

  @Test
  public void getClassmateDiscussionWork_Teacher_ReturnAllPosts()
      throws IOException, JSONException, NoSuchMethodException, ObjectNotFoundException {
    expectPeriod(run1Period1Id, run1Period1);
    setupTeacher1();
    expectComponentType(controller.DISCUSSION_TYPE);
    List<StudentWork> studentWork = Arrays.asList(post(1, true), post(2, false));
    expectStudentWork(studentWork);
    replayAll();
    assertEquals(studentWork, controller.getClassmateDiscussionWork(teacherAuth, run1,
        run1Period1Id, NODE_ID1, COMPONENT_ID1));
    verifyAll();
  }

  @Test
  public void getClassmateDiscussionAnnotations_Student_ReturnFlagsOnVisiblePosts()
      throws IOException, JSONException, NoSuchMethodException, ObjectNotFoundException {
    setupStudent1InRunAndInPeriod();
    expectComponentType(controller.DISCUSSION_TYPE);
    StudentWork visible = post(1, true);
    StudentWork hidden = post(2, true);
    StudentWork unsubmitted = post(3, false);
    expectStudentWork(Arrays.asList(visible, hidden, unsubmitted));
    Annotation visibleFlag = flag(visible, "Undo Delete", 1, 1);
    expectFlags(Arrays.asList(1, 2), Arrays.asList(visibleFlag, flag(hidden, "Delete", 2, 1)));
    replayAll();
    assertEquals(Arrays.asList(visibleFlag), controller.getClassmateDiscussionAnnotations(
        studentAuth, run1, run1Period1Id, NODE_ID1, COMPONENT_ID1));
    verifyAll();
  }

  @Test
  public void getClassmateDiscussionAnnotations_Teacher_ReturnAllAnnotations()
      throws IOException, JSONException, NoSuchMethodException, ObjectNotFoundException {
    expectPeriod(run1Period1Id, run1Period1);
    setupTeacher1();
    expectComponentType(controller.DISCUSSION_TYPE);
    List<Annotation> annotations = Arrays.asList(new Annotation(), new Annotation());
    expectAnnotations(annotations);
    replayAll();
    assertEquals(annotations, controller.getClassmateDiscussionAnnotations(teacherAuth, run1,
        run1Period1Id, NODE_ID1, COMPONENT_ID1));
    verifyAll();
  }

  private StudentWork post(int id, boolean isSubmit) {
    StudentWork work = new StudentWork();
    work.setId(id);
    work.setIsSubmit(isSubmit);
    return work;
  }

  private Annotation flag(StudentWork work, String action, int id, long serverSaveTime) {
    Annotation annotation = new Annotation();
    annotation.setId(id);
    annotation.setType("inappropriateFlag");
    annotation.setStudentWork(work);
    annotation.setData("{\"action\":\"" + action + "\"}");
    annotation.setServerSaveTime(new Timestamp(serverSaveTime));
    return annotation;
  }

  private void expectFlags(List<Integer> studentWorkIds, List<Annotation> flags) {
    expect(vleService.getAnnotationsOnStudentWork(run1, "inappropriateFlag",
        new HashSet<>(studentWorkIds))).andReturn(flags);
  }

  private List<Integer> ids(List<StudentWork> studentWork) {
    return studentWork.stream().map(StudentWork::getId).collect(Collectors.toList());
  }
}
