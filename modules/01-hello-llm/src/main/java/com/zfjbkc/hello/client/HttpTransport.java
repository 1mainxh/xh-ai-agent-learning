package com.zfjbkc.hello.client;

import java.io.InputStream;

public interface HttpTransport {

    HttpResponse exchange(String url, String jsonBody, boolean expectStream);

    record HttpResponse(int statusCode, InputStream body, boolean stream) implements AutoCloseable {
        @Override
        public void close() throws Exception {
            if (body != null) {
                body.close();
            }
        }
    }
}
