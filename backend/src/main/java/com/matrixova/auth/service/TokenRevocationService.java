package com.matrixova.auth.service;

import com.matrixova.auth.repository.RefreshTokenRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class TokenRevocationService {

    private final RefreshTokenRepository refreshTokenRepository;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void revokeFamilyOnBreach(UUID familyId) {
        log.warn("Breach detected: Revoked refresh token attempted reuse. Revoking token family {}", familyId);
        refreshTokenRepository.revokeFamily(familyId);
    }
}
