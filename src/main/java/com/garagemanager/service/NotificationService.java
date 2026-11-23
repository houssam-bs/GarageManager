package com.garagemanager.service;

import com.garagemanager.dao.NotificationDao;
import com.garagemanager.model.Notification;
import com.garagemanager.util.Session;

import java.sql.SQLException;
import java.util.List;

/** Notifications de l'utilisateur connecte (jamais celles des autres). */
public class NotificationService {
    private final NotificationDao dao = new NotificationDao();

    public List<Notification> mine() throws SQLException { return dao.findByRecipient(Session.currentUserId(), 100); }
    public int unreadCount() throws SQLException { return dao.countUnread(Session.currentUserId()); }
    public void markRead(long id) throws SQLException { dao.markRead(id, Session.currentUserId()); }
    public void markAllRead() throws SQLException { dao.markAllRead(Session.currentUserId()); }
}
