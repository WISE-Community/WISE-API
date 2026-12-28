package org.wise.portal.presentation.web.controllers.student;

import java.io.IOException;
import java.util.List;

import org.json.JSONException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.annotation.Secured;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.wise.portal.dao.ObjectNotFoundException;
import org.wise.portal.domain.group.Group;
import org.wise.portal.domain.run.Run;
import org.wise.vle.domain.annotation.wise5.Annotation;
import org.wise.vle.domain.work.StudentWork;

@RestController
@Secured({ "ROLE_STUDENT", "ROLE_TEACHER" })
@RequestMapping("/api/classmate/discussion")
public class ClassmateDiscussionDataController extends ClassmateDataController {

  String DISCUSSION_TYPE = "Discussion";

  @GetMapping("/student-work/{runId}/{periodId}/{nodeId}/{componentId}")
  public List<StudentWork> getClassmateDiscussionWork(Authentication auth,
      @PathVariable("runId") Run run, @PathVariable Long periodId, @PathVariable String nodeId,
      @PathVariable String componentId) throws IOException, JSONException, ObjectNotFoundException {
    Group period = groupService.retrieveById(periodId);
    boolean isTeacher = isTeacherOfRun(auth, run);
    if (isAllowedToGetData(auth, isTeacher, run, period, nodeId, componentId)) {
      List<StudentWork> studentWork = getStudentWork(run, period, nodeId, componentId);
      return isTeacher ? studentWork : getVisiblePosts(run, studentWork);
    } else {
      throw new AccessDeniedException(NOT_PERMITTED);
    }
  }

  @GetMapping("/annotations/{runId}/{periodId}/{nodeId}/{componentId}")
  public List<Annotation> getClassmateDiscussionAnnotations(Authentication auth,
      @PathVariable("runId") Run run, @PathVariable Long periodId, @PathVariable String nodeId,
      @PathVariable String componentId) throws IOException, JSONException, ObjectNotFoundException {
    Group period = groupService.retrieveById(periodId);
    boolean isTeacher = isTeacherOfRun(auth, run);
    if (isAllowedToGetData(auth, isTeacher, run, period, nodeId, componentId)) {
      if (isTeacher) {
        return getAnnotations(run, period, nodeId, componentId);
      }
      List<StudentWork> submitted = DiscussionStudentProjection
          .submitted(getStudentWork(run, period, nodeId, componentId));
      List<Annotation> flags = getFlags(run, submitted);
      return DiscussionStudentProjection
          .flagsOn(DiscussionStudentProjection.notHidden(submitted, flags), flags);
    } else {
      throw new AccessDeniedException(NOT_PERMITTED);
    }
  }

  private List<StudentWork> getVisiblePosts(Run run, List<StudentWork> studentWork) {
    List<StudentWork> submitted = DiscussionStudentProjection.submitted(studentWork);
    return DiscussionStudentProjection.notHidden(submitted, getFlags(run, submitted));
  }

  private List<Annotation> getFlags(Run run, List<StudentWork> posts) {
    return vleService.getAnnotationsOnStudentWork(run,
        DiscussionStudentProjection.INAPPROPRIATE_FLAG, DiscussionStudentProjection.ids(posts));
  }

  private boolean isAllowedToGetData(Authentication auth, boolean isTeacher, Run run,
      Group period, String nodeId, String componentId)
      throws IOException, JSONException, ObjectNotFoundException {
    return (isTeacher || isStudentInRunAndPeriod(auth, run, period))
        && isDiscussionComponent(run, nodeId, componentId);
  }

  private boolean isDiscussionComponent(Run run, String nodeId, String componentId)
      throws IOException, JSONException, ObjectNotFoundException {
    return isComponentType(run, nodeId, componentId, DISCUSSION_TYPE);
  }
}
