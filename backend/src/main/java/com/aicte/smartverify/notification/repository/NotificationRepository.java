package com.aicte.smartverify.notification.repository;

import com.aicte.smartverify.notification.entity.Notification;
import java.util.Collection;
import java.util.List;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;

public interface NotificationRepository extends JpaRepository<Notification, Long> {
    Page<Notification> findByRecipientIdOrderByCreatedAtDescIdDesc(Long recipientId, Pageable pageable);
    long countByRecipientIdAndReadAtIsNull(Long recipientId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    List<Notification> findByIdInAndRecipientId(Collection<Long> ids, Long recipientId);
}
