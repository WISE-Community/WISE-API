/**
 * Copyright (c) 2008-2015 Regents of the University of California (Regents).
 * Created by WISE, Graduate School of Education, University of California, Berkeley.
 *
 * This software is distributed under the GNU General Public License, v3,
 * or (at your option) any later version.
 *
 * Permission is hereby granted, without written agreement and without license
 * or royalty fees, to use, copy, modify, and distribute this software and its
 * documentation for any purpose, provided that the above copyright notice and
 * the following two paragraphs appear in all copies of this software.
 *
 * REGENTS SPECIFICALLY DISCLAIMS ANY WARRANTIES, INCLUDING, BUT NOT LIMITED TO,
 * THE IMPLIED WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR
 * PURPOSE. THE SOFTWARE AND ACCOMPANYING DOCUMENTATION, IF ANY, PROVIDED
 * HEREUNDER IS PROVIDED "AS IS". REGENTS HAS NO OBLIGATION TO PROVIDE
 * MAINTENANCE, SUPPORT, UPDATES, ENHANCEMENTS, OR MODIFICATIONS.
 *
 * IN NO EVENT SHALL REGENTS BE LIABLE TO ANY PARTY FOR DIRECT, INDIRECT,
 * SPECIAL, INCIDENTAL, OR CONSEQUENTIAL DAMAGES, INCLUDING LOST PROFITS,
 * ARISING OUT OF THE USE OF THIS SOFTWARE AND ITS DOCUMENTATION, EVEN IF
 * REGENTS HAS BEEN ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.
 */
package org.wise.portal.dao.project.impl;

import java.util.List;
import java.util.Set;

import jakarta.persistence.TypedQuery;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Root;

import org.springframework.stereotype.Repository;
import org.wise.portal.dao.ObjectNotFoundException;
import org.wise.portal.dao.impl.AbstractHibernateDao;
import org.wise.portal.dao.project.TagDao;
import org.wise.portal.domain.Tag;
import org.wise.portal.domain.impl.TagImpl;
import org.wise.portal.domain.project.impl.ProjectImpl;
import org.wise.portal.domain.run.Run;

/**
 * @author Patrick Lawler
 */
@Repository
public class HibernateTagDao extends AbstractHibernateDao<Tag> implements TagDao<Tag> {

  @Override
  protected Class<? extends Tag> getDataObjectClass() {
    return TagImpl.class;
  }

  /**
   * @see org.wise.portal.dao.project.TagDao#getTagByName(java.lang.String)
   */
  @SuppressWarnings("unchecked")
  public Tag getTagByName(String name) {
    CriteriaBuilder cb = getCriteriaBuilder();
    CriteriaQuery<TagImpl> cq = cb.createQuery(TagImpl.class);
    Root<TagImpl> tagRoot = cq.from(TagImpl.class);
    cq.select(tagRoot).where(cb.equal(tagRoot.get("name"), name));
    TypedQuery<TagImpl> query = entityManager.createQuery(cq);
    List<TagImpl> tags = query.getResultList();
    if (tags.size() == 0) {
      return null;
    } else {
      return tags.getFirst();
    }
  }

  public void removeIfOrphaned(Integer tagId) {
    CriteriaBuilder cb = getCriteriaBuilder();
    CriteriaQuery<ProjectImpl> cq = cb.createQuery(ProjectImpl.class);
    Root<ProjectImpl> projectRoot = cq.from(ProjectImpl.class);
    Root<TagImpl> tagRoot = cq.from(TagImpl.class);
    cq.select(projectRoot).where(cb.and(cb.equal(tagRoot.get("id"), tagId),
        cb.isMember(tagRoot, projectRoot.<Set<TagImpl>> get("tags")))).distinct(true);
    TypedQuery<ProjectImpl> query = entityManager.createQuery(cq);
    List<ProjectImpl> projects = query.getResultList();
    if (projects.size() == 0) {
      try {
        Tag tag = this.getById(tagId);
        this.delete(tag);
      } catch (ObjectNotFoundException e) {
        e.printStackTrace();
      }
    }
  }

  @Override
  @SuppressWarnings("unchecked")
  public List<Tag> getTags(Run run) {
    CriteriaBuilder cb = getCriteriaBuilder();
    CriteriaQuery<TagImpl> cq = cb.createQuery(TagImpl.class);
    Root<TagImpl> tagRoot = cq.from(TagImpl.class);
    cq.select(tagRoot).where(cb.equal(tagRoot.get("run").get("id"), run.getId()));
    TypedQuery<TagImpl> query = entityManager.createQuery(cq);
    return (List<Tag>) (Object) query.getResultList();
  }

  @Override
  public Tag getTag(Run run, String name) {
    CriteriaBuilder cb = getCriteriaBuilder();
    CriteriaQuery<TagImpl> cq = cb.createQuery(TagImpl.class);
    Root<TagImpl> tagRoot = cq.from(TagImpl.class);
    cq.select(tagRoot).where(cb.and(cb.equal(tagRoot.get("run").get("id"), run.getId()),
        cb.equal(tagRoot.get("name"), name)));
    TypedQuery<TagImpl> query = entityManager.createQuery(cq);
    return (Tag) query.getResultStream().findFirst().orElse(null);
  }
}
