package com.iagora.backend.modules.identidade.autenticacao;
import java.util.Optional;
import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

public interface UserRepository extends JpaRepository <User, Integer>{

    Optional<User> findByEmail(String email);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<User> findByEmailIgnoreCase(String email);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<User> findWithLockById(Integer id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<User> findByConfirmacaoEmailHash(String hash);

    boolean existsByIdAndEmailVerificacaoId(Integer id, String emailVerificacaoId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<User> findByGoogleSubject(String googleSubject);

    boolean existsByEmail(String email);
}
