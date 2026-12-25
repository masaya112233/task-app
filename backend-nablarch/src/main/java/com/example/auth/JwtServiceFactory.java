package com.example.auth;

import java.time.Duration;
import java.util.Base64;

import com.example.token.JwtService;

import nablarch.core.repository.di.ComponentFactory;

/**
 * 設定ファイルの値から JwtService を作る。
 * Nablarch の設定ファイルは setter で値を渡すので、コンストラクターで受け取る JwtService は直接登録できない。
 */
public class JwtServiceFactory implements ComponentFactory<JwtService>{
    
    private String secret;
    private String issuer;
    private int ttlSeconds;

    /** JwtService を作る。起動時に Nablarch から呼ばれ、返したものが部品として登録される。 */
    @Override
    public JwtService createObject() {
        byte[] secretBytes = Base64.getDecoder().decode(secret);
        return new JwtService(secretBytes, issuer, Duration.ofSeconds(ttlSeconds));
    }

    public void setSecret(String secret) {
        this.secret = secret;
    }

    public void setIssuer(String issuer) {
        this.issuer = issuer;
    }

    public void setTtlSeconds(int ttlSeconds) {
        this.ttlSeconds = ttlSeconds;
    }
}
