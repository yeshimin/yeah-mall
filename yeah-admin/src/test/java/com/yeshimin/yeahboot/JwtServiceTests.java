package com.yeshimin.yeahboot;

import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import com.yeshimin.yeahboot.auth.common.properties.AuthTokenProperties;
import com.yeshimin.yeahboot.auth.common.properties.JwtProperties;
import com.yeshimin.yeahboot.auth.domain.vo.JwtPayloadVo;
import com.yeshimin.yeahboot.auth.service.JwtService;
import com.yeshimin.yeahboot.common.common.consts.CommonConsts;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;

class JwtServiceTests {

    @Test
    void decodesIssuedPayloadWithoutUsingAnExpiredFixture() {
        JwtService jwtService = new JwtService(mock(JwtProperties.class), mock(AuthTokenProperties.class));
        long issuedAt = System.currentTimeMillis();
        long expiresAt = issuedAt + 60_000L;
        String token = JWT.create()
                .withAudience("1")
                .withSubject("admin")
                .withClaim(CommonConsts.JWT_CLAIM_TERMINAL, "web")
                .withClaim(CommonConsts.JWT_CLAIM_IAT_MS, issuedAt)
                .withClaim(CommonConsts.JWT_CLAIM_EXP_MS, expiresAt)
                .sign(Algorithm.HMAC256("unit-test-secret"));

        JwtPayloadVo result = jwtService.decodePayload(token);

        assertEquals("1", result.getAud());
        assertEquals("admin", result.getSub());
        assertEquals("web", result.getTerm());
        assertEquals(issuedAt, result.getIatMs().longValue());
        assertEquals((int) (expiresAt / 1000), result.getExp().intValue());
    }
}
