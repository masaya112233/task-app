package com.example.common;

import nablarch.fw.ExecutionContext;
import nablarch.fw.jaxrs.JaxRsErrorLogWriter;
import nablarch.fw.web.HttpRequest;
import nablarch.fw.web.HttpResponse;

/** 500 番台のエラーだけをログに出す。401 や 404 はふだんから起きるので、本当の障害が埋もれないようにする。 */
public class ServerErrorLogWriter extends JaxRsErrorLogWriter {

    @Override
    public void write(HttpRequest request, HttpResponse response, ExecutionContext context, Throwable throwable) {
        if (response.getStatusCode() >= 500) {
            super.write(request, response, context, throwable);
        }
    }
}
