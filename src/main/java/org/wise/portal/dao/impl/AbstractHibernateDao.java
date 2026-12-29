/**
 * Copyright (c) 2008-2025 Regents of the University of California (Regents).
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
package org.wise.portal.dao.impl;

import java.io.Serializable;
import java.util.List;

import jakarta.annotation.Resource;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.PersistenceUnitUtil;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;

import org.hibernate.Hibernate;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.springframework.transaction.annotation.Transactional;
import org.wise.portal.dao.ObjectNotFoundException;
import org.wise.portal.dao.SimpleDao;

/**
 * @author Cynick Young
 * @author Hiroki Terashima
 */
public abstract class AbstractHibernateDao<T> implements SimpleDao<T> {

  @PersistenceContext
  protected EntityManager entityManager;

  @Resource
  private SessionFactory sessionFactory;

  @Transactional
  public void delete(T object) {
    sessionFactory.getCurrentSession().remove(object);
  }

  @Transactional
  public void save(T object) {
    Session session = sessionFactory.getCurrentSession();
    if (session.contains(object)) {
      return;
    }
    if (isNew(session, object)) {
      session.persist(object);
    } else {
      session.merge(object);
    }
  }

  /**
   * Some entities (e.g. projects and runs) have their id assigned before they are first saved, so
   * having an id does not mean that the object is already in the data store.
   */
  private boolean isNew(Session session, T object) {
    PersistenceUnitUtil util = sessionFactory.getPersistenceUnitUtil();
    Object id = util.getIdentifier(object);
    if (id == null) {
      return true;
    }
    Class<?> entityClass = Hibernate.getClass(object);
    if (sessionFactory.getMetamodel().entity(entityClass).hasVersionAttribute()) {
      return util.getVersion(object) == null;
    }
    return session.find(entityClass, id) == null;
  }

  @SuppressWarnings("unchecked")
  public List<T> getList() {
    CriteriaBuilder cb = getCriteriaBuilder();
    CriteriaQuery cq = cb.createQuery(getDataObjectClass());
    cq.from(getDataObjectClass());
    return sessionFactory.getCurrentSession().createQuery(cq).getResultList();
  }

  public T getById(Serializable id) throws ObjectNotFoundException {
    T object = null;
    try {
      if (id instanceof Integer) {
        object = sessionFactory.getCurrentSession().get(this.getDataObjectClass(),
            Integer.valueOf(id.toString()));
      } else {
        object = sessionFactory.getCurrentSession().get(this.getDataObjectClass(),
            Long.valueOf(id.toString()));
      }
    } catch (NumberFormatException e) {
      return null;
    }
    if (object == null) {
      // TODO: make ObjectNotFoundException accept non-long id's. We'll need this for Integer id's.
      throw new ObjectNotFoundException((Long) id, this.getDataObjectClass());
    }
    return object;
  }

  protected CriteriaBuilder getCriteriaBuilder() {
    return sessionFactory.getCurrentSession().getCriteriaBuilder();
  }

  protected abstract Class<? extends T> getDataObjectClass();
}
