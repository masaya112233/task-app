package com.example.common;

import nablarch.fw.ExecutionContext;
import nablarch.fw.jaxrs.JaxRsErrorLogWriter;
import nablarch.fw.web.HttpRequest;
import nablarch.fw.web.HttpResponse;

/**
 * 500 番台のエラーだけをログに出す。
 * 標準の部品は 401 や 404 も重大なエラーとして記録し、本当の障害が埋もれてしまうため。
 */
public class ServerErrorLogWriter extends JaxRsErrorLogWriter {

    /** 応答が 500 番台のときだけ、標準の処理でログに出す。 */
    @Override
    public void write(HttpRequest request, HttpResponse response, ExecutionContext context, Throwable throwable) {
        if (response.getStatusCode() >= 500) {
            super.write(request, response, context, throwable);
        }
    }
}
