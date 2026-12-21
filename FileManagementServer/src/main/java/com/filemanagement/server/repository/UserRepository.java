package com.filemanagement.server.repository;

import com.filemanagement.server.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Integer> {

    Optional<User> findByUsername(String username);

    Optional<User> findByEmail(String email);

    boolean existsByUsername(String username);

    boolean existsByEmail(String email);

    boolean existsByIdentificationNumberAndStatusNot(String identificationNumber, User.UserStatus excludedStatus);

    List<User> findByStatus(User.UserStatus status);

    List<User> findByStatusNot(User.UserStatus status);

    @Query("SELECT u FROM User u WHERE u.roleId = :roleId")
    List<User> findByRoleId(@Param("roleId") Integer roleId);

    @Modifying
    @Query("UPDATE User u SET u.lastLogin = CURRENT_TIMESTAMP WHERE u.id = :userId")
    void updateLastLogin(@Param("userId") Integer userId);

    @Modifying
    @Query("UPDATE User u SET u.usedStorage = u.usedStorage + :delta WHERE u.id = :userId")
    void updateUsedStorage(@Param("userId") Integer userId, @Param("delta") Long delta);

    @Query("SELECT u FROM User u WHERE u.status <> :excludedStatus AND (u.username LIKE %:query% OR u.fullName LIKE %:query% OR u.email LIKE %:query%)")
    List<User> searchActiveUsers(@Param("query") String query, @Param("excludedStatus") User.UserStatus excludedStatus);
}
