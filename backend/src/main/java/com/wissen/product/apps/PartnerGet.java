package com.wissen.product.apps;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.regex.Pattern;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;

/**
 * One GET to a partner app, with a limit on the whole answer. It follows no redirect,
 * keeps no cookie and doesn't try again.
 */
@Component
public class PartnerGet {

    /** Why there is no answer. The words are fixed: nothing of the call may reach a log. */
    public static class Failed extends Exception {

        Failed(String reason) {
            super(reason);
        }

        /** For a 200 answer whose body the caller can't use. */
        public static Failed unreadable() {
            return new Failed("unreadable");
        }
    }

    /** Unencrypted calls stay on this computer. */
    private static final Set<String> OWN_COMPUTER = Set.of("localhost", "127.0.0.1", "host.docker.internal");

    private static final Pattern USABLE_KEY = Pattern.compile("[\\x21-\\x7e]{" + AppLinks.SHORTEST_KEY + ",}");

    private final AppLinks links;
    private final HttpClient http = HttpClient.newBuilder()
            .followRedirects(HttpClient.Redirect.NEVER)
            .build();

    PartnerGet(AppLinks links) {
        this.links = links;
    }

    /** The body of a 200 answer, and nothing else counts as an answer. */
    public byte[] body(String name, String path, Duration wait) throws Failed {
        AppLinks.Partner partner = links.partners().get(name);
        if (partner == null) {
            throw new Failed("not set up");
        }
        HttpRequest request = HttpRequest.newBuilder(address(partner.url(), path))
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + usable(partner.key()))
                .GET()
                .build();
        CompletableFuture<HttpResponse<byte[]>> sent = http.sendAsync(request, HttpResponse.BodyHandlers.ofByteArray());
        HttpResponse<byte[]> answer;
        try {
            // The client's own timeout ends at the first byte. This one covers the whole answer.
            answer = sent.get(wait.toMillis(), TimeUnit.MILLISECONDS);
        } catch (TimeoutException slow) {
            sent.cancel(true);
            throw new Failed("too slow");
        } catch (ExecutionException broken) {
            // Without the cause: its text may quote what was sent or received.
            throw new Failed("no connection");
        } catch (InterruptedException stopping) {
            sent.cancel(true);
            Thread.currentThread().interrupt();
            throw new Failed("interrupted");
        }
        if (answer.statusCode() != 200) {
            throw new Failed("refused");
        }
        return answer.body();
    }

    static URI address(String base, String path) throws Failed {
        URI address;
        try {
            address = URI.create(base.replaceAll("/+$", "") + path);
        } catch (IllegalArgumentException unreadable) {
            throw new Failed("unusable address");
        }
        String host = address.getHost();
        boolean encrypted = "https".equalsIgnoreCase(address.getScheme());
        boolean own = "http".equalsIgnoreCase(address.getScheme()) && host != null
                && OWN_COMPUTER.contains(host.toLowerCase(Locale.ROOT));
        if (host == null || !(encrypted || own)) {
            throw new Failed("unusable address");
        }
        return address;
    }

    static String usable(String key) throws Failed {
        if (!USABLE_KEY.matcher(key).matches()) {
            throw new Failed("unusable key");
        }
        return key;
    }
}
