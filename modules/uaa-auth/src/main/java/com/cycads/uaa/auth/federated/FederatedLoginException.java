package com.cycads.uaa.auth.federated;

/**
 * 联邦登录链路上的异常，消息会直接显示在错误页上，便于对接排查。
 */
public class FederatedLoginException extends RuntimeException {

    public FederatedLoginException(String message) {
        super(message);
    }
}
