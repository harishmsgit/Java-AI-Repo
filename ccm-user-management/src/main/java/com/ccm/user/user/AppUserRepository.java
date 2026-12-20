package com.ccm.user.user;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface AppUserRepository extends JpaRepository<AppUser, String> {
    Optional<AppUser> findByOktaSubject(String oktaSubject);
    Optional<AppUser> findByEmailIgnoreCase(String email);
    List<AppUser> findAllByOrderByLastNameAscFirstNameAsc();
}
