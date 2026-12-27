package com.wissen.product.acceptance;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import com.jayway.jsonpath.JsonPath;
import com.wissen.product.account.Role;
import com.wissen.product.auth.SignedInUser;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** What the tests of positions and skills share. Everything goes through the app's addresses. */
public abstract class BenchApi extends Acceptance {

    /** One company with one user of each of the three roles. */
    protected record Bench(SignedInUser admin, SignedInUser recruiter, SignedInUser manager) {
    }

    protected Bench bench(String name) {
        SignedInUser admin = company(name);
        return new Bench(admin, user(admin.companyId(), Role.valueOf("RECRUITER")),
                user(admin.companyId(), Role.valueOf("DELIVERY_MANAGER")));
    }

    protected static String write(Object value) {
        if (value == null) {
            return "null";
        }
        if (value instanceof Number || value instanceof Boolean) {
            return value.toString();
        }
        if (value instanceof Map<?, ?> map) {
            return map.entrySet().stream()
                    .map(e -> write(e.getKey().toString()) + ":" + write(e.getValue()))
                    .collect(Collectors.joining(",", "{", "}"));
        }
        if (value instanceof List<?> list) {
            return list.stream().map(BenchApi::write).collect(Collectors.joining(",", "[", "]"));
        }
        StringBuilder text = new StringBuilder("\"");
        for (char c : value.toString().toCharArray()) {
            if (c == '"' || c == '\\') {
                text.append('\\').append(c);
            } else if (c < ' ') {
                text.append(String.format("\\u%04x", (int) c));
            } else {
                text.append(c);
            }
        }
        return text.append('"').toString();
    }

    private Answer withBody(MockHttpServletRequestBuilder request, SignedInUser who, Object body)
            throws Exception {
        return send(request.with(as(who)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(write(body)));
    }

    protected Answer postSkill(SignedInUser who, String name) throws Exception {
        return withBody(post("/api/skills"), who, Map.of("name", name));
    }

    protected Answer rename(SignedInUser who, String id, String oldName, String name)
            throws Exception {
        return withBody(patch("/api/skills/" + id), who, Map.of("name", name, "oldName", oldName));
    }

    /** Adds a skill, which must work, and gives its id. */
    protected String skill(SignedInUser who, String name) throws Exception {
        Answer answer = postSkill(who, name);
        assertThat(answer.status()).as("adding the skill " + name + ": " + answer.body())
                .isEqualTo(201);
        return JsonPath.read(answer.body(), "$.id");
    }

    protected List<String> skillNames(SignedInUser who) throws Exception {
        Answer answer = send(get("/api/skills").with(as(who)));
        assertThat(answer.status()).as("the list of skills").isEqualTo(200);
        return JsonPath.read(answer.body(), "$[*].name");
    }

    /** What the form sends when adding. The id is the one the form made. */
    protected static Map<String, Object> position(String codeName, String title, String location,
            String status, String dateOpened, String... skillIds) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("id", UUID.randomUUID().toString());
        body.put("codeName", codeName);
        body.put("title", title);
        body.put("skillIds", Arrays.asList(skillIds));
        body.put("location", location);
        body.put("status", status);
        body.put("dateOpened", dateOpened);
        return body;
    }

    protected Answer postPosition(SignedInUser who, Map<String, Object> body) throws Exception {
        return withBody(post("/api/positions"), who, body);
    }

    protected Answer putPosition(SignedInUser who, String id, Map<String, Object> body)
            throws Exception {
        return withBody(put("/api/positions/" + id), who, body);
    }

    /** Adds a position, which must work, and gives its id. */
    protected String added(SignedInUser who, Map<String, Object> body) throws Exception {
        Answer answer = postPosition(who, body);
        assertThat(answer.status()).as("adding a position: " + answer.body()).isEqualTo(201);
        return JsonPath.read(answer.body(), "$.id");
    }

    protected Map<String, Object> read(SignedInUser who, String id) throws Exception {
        Answer answer = send(get("/api/positions/" + id).with(as(who)));
        assertThat(answer.status()).as("opening a position: " + answer.body()).isEqualTo(200);
        return JsonPath.read(answer.body(), "$");
    }

    /** What the form sends when editing: the values as they are now, and their version. */
    protected Map<String, Object> form(SignedInUser who, String id) throws Exception {
        Map<String, Object> now = read(who, id);
        Map<String, Object> body = new LinkedHashMap<>();
        for (String key : List.of("codeName", "title", "location", "status", "dateOpened",
                "version")) {
            body.put(key, now.get(key));
        }
        List<String> ids = new ArrayList<>();
        for (Object one : (List<?>) now.get("skills")) {
            ids.add((String) ((Map<?, ?>) one).get("id"));
        }
        body.put("skillIds", ids);
        return body;
    }

    @SuppressWarnings("unchecked")
    protected static List<String> skillsOf(Map<String, Object> position) {
        return ((List<Map<String, Object>>) position.get("skills")).stream()
                .map(s -> (String) s.get("name")).toList();
    }

    /** One page of the list. Filters come as name, value, name, value. */
    protected Answer list(SignedInUser who, String... filters) throws Exception {
        MockHttpServletRequestBuilder request = get("/api/positions").with(as(who));
        for (int i = 0; i < filters.length; i += 2) {
            request.param(filters[i], filters[i + 1]);
        }
        Answer answer = send(request);
        assertThat(answer.status()).as("the list of positions: " + answer.body()).isEqualTo(200);
        return answer;
    }

    protected List<String> codes(SignedInUser who, String... filters) throws Exception {
        return JsonPath.read(list(who, filters).body(), "$.entries[*].codeName");
    }

    protected int total(SignedInUser who, String... filters) throws Exception {
        return JsonPath.<Number>read(list(who, filters).body(), "$.total").intValue();
    }

    protected Answer remove(SignedInUser who, String path) throws Exception {
        return send(delete(path).with(as(who)).with(csrf()));
    }

    protected List<Entry> logOf(SignedInUser admin, String kind) throws Exception {
        return log(admin, Map.of("kind", kind));
    }
}
