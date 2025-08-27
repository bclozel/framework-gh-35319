package com.test.spring;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import org.eclipse.jetty.client.HttpClient;
import org.eclipse.jetty.client.transport.HttpClientTransportDynamic;
import org.eclipse.jetty.io.ArrayByteBufferPool;
import org.eclipse.jetty.io.ArrayByteBufferPool.Tracking;
import org.eclipse.jetty.io.ClientConnector;
import org.eclipse.jetty.util.ssl.SslContextFactory;
import org.springframework.http.client.reactive.JettyClientHttpConnector;
import org.springframework.web.reactive.function.client.WebClient;

public class WebClientBuilderStoreExecutor {
    public static void main(String[] args) throws Exception {
        ClientConnector clientConnector = new ClientConnector();

        HttpClient httpClient = new HttpClient(new HttpClientTransportDynamic(clientConnector));

        Tracking tracking = new Tracking();

        httpClient.setByteBufferPool(tracking);

        WebClient client =  WebClient.builder()
                        .clientConnector(new JettyClientHttpConnector(httpClient))
                        .build();


        Map<Integer, String> results = new ConcurrentHashMap<>();
        ExecutorService executor = Executors.newFixedThreadPool(50);

        for (int i = 0; i < 10; i++) {
            final int index = i;
            executor.submit(
                    () -> {
                        String block =
                                client.get()
                                        .uri("http://httpbin.org/anything")
                                        .retrieve()
                                        .bodyToMono(String.class)
                                        .block();
                        results.put(index, block);
                    });
        }

        executor.shutdown();
        executor.awaitTermination(60, TimeUnit.SECONDS);

        System.out.println(
                "Completed request. Results stored in HashMap with "
                        + results.size()
                        + " entries.");
        System.out.println("Leaks count: " + tracking.getLeaks().size());
		System.out.println(tracking.dumpLeaks());
    }
}
