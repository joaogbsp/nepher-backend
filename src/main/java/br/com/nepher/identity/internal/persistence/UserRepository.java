package br.com.nepher.identity.internal.persistence;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import br.com.nepher.identity.internal.domain.User;

public interface UserRepository extends JpaRepository<User, UUID> {

    Optional<User> findByIdentityIssuerAndIdentitySubject(String identityIssuer, String identitySubject);

    @Query("select u.active from User u where u.identityIssuer = :issuer and u.identitySubject = :subject")
    Optional<Boolean> findActiveFlag(@Param("issuer") String issuer, @Param("subject") String subject);
}
