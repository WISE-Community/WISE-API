package org.wise.portal.presentation.web.controllers.student;

import java.sql.Timestamp;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.json.JSONException;
import org.json.JSONObject;
import org.wise.vle.domain.annotation.wise5.Annotation;
import org.wise.vle.domain.work.StudentWork;

/**
 * Selects what a student may receive from a Discussion: submitted posts that the teacher has not
 * hidden, and the inappropriate flags on those posts.
 */
final class DiscussionStudentProjection {

  static final String INAPPROPRIATE_FLAG = "inappropriateFlag";

  private static final Comparator<Annotation> SAVE_ORDER = Comparator
      .comparing(Annotation::getServerSaveTime,
          Comparator.nullsFirst(Comparator.<Timestamp>naturalOrder()))
      .thenComparing(Annotation::getId, Comparator.nullsFirst(Comparator.<Integer>naturalOrder()));

  private DiscussionStudentProjection() {
  }

  static List<StudentWork> submitted(List<StudentWork> studentWork) {
    return studentWork.stream().filter(work -> Boolean.TRUE.equals(work.getIsSubmit()))
        .collect(Collectors.toList());
  }

  static Set<Integer> ids(List<StudentWork> studentWork) {
    return studentWork.stream().map(StudentWork::getId).collect(Collectors.toSet());
  }

  static List<StudentWork> notHidden(List<StudentWork> posts, List<Annotation> flags) {
    Map<Integer, Annotation> latestFlags = latestFlagByStudentWorkId(flags);
    return posts.stream().filter(post -> !isHidden(latestFlags.get(post.getId())))
        .collect(Collectors.toList());
  }

  static List<Annotation> flagsOn(List<StudentWork> posts, List<Annotation> flags) {
    Set<Integer> ids = ids(posts);
    return flags.stream().filter(flag -> ids.contains(flag.getStudentWork().getId()))
        .collect(Collectors.toList());
  }

  private static Map<Integer, Annotation> latestFlagByStudentWorkId(List<Annotation> flags) {
    Map<Integer, Annotation> latest = new HashMap<>();
    for (Annotation flag : flags) {
      latest.merge(flag.getStudentWork().getId(), flag,
          (current, other) -> SAVE_ORDER.compare(other, current) > 0 ? other : current);
    }
    return latest;
  }

  private static boolean isHidden(Annotation latestFlag) {
    if (latestFlag == null) {
      return false;
    }
    try {
      return "Delete".equals(new JSONObject(latestFlag.getData()).optString("action"));
    } catch (JSONException e) {
      return false;
    }
  }
}
