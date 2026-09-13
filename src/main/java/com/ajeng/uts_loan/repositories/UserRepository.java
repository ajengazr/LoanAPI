package com.ajeng.uts_loan.repositories;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.ajeng.uts_loan.models.Customer;
import com.ajeng.uts_loan.models.User;

@Repository
public interface UserRepository extends JpaRepository<User, Integer> {

    boolean existsByUsername(String username);

    /** Satu nasabah hanya boleh tertaut ke satu akun. */
    boolean existsByCustomer(Customer customer);

    /**
     * Dipakai pada setiap permintaan ber-token, jadi nasabah tertaut ikut
     * diambil sekaligus untuk menghindari kueri tambahan di filter.
     */
    @Query("select u from User u left join fetch u.customer where u.username = :username")
    Optional<User> findByUsernameWithCustomer(@Param("username") String username);
}
