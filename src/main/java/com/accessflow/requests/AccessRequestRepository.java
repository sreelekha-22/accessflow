package com.accessflow.requests;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
public interface AccessRequestRepository extends JpaRepository<AccessRequest, UUID> {
 List<AccessRequest> findAllByRequesterIdOrderByCreatedAtDesc(String requesterId);
 Optional<AccessRequest> findByIdAndRequesterId(UUID id,String requesterId);
 List<AccessRequest> findAllByStatusOrderByCreatedAtAsc(AccessRequestStatus status);
}
