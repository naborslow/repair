package repair;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class WebTest {
    @Autowired MockMvc mvc;

    @Test
    void createAssignAndRead() throws Exception {
        String location = mvc.perform(post("/tickets").contentType(APPLICATION_JSON).content("""
                {"deviceName":"PC","issueDescription":"Noise"}
                """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/tickets/4"))
                .andExpect(jsonPath("$.priority").value("NORMAL"))
                .andReturn().getResponse().getHeader("Location");

        mvc.perform(patch(location + "/status").contentType(APPLICATION_JSON).content("""
                {"status":"IN_PROGRESS","technicianId":2}
                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"));
        mvc.perform(get(location)).andExpect(status().isOk())
                .andExpect(jsonPath("$.technicianId").value(2));
    }

    @Test
    void errorsInOrder() throws Exception {
        check(999, "{", 400, "INVALID_REQUEST");
        check(999, "{\"status\":\"READY\",\"resolution\":\" \"}", 400, "INVALID_REQUEST");
        String assign = "{\"status\":\"IN_PROGRESS\",\"technicianId\":999}";
        check(999, assign, 404, "TICKET_NOT_FOUND");
        check(2, assign, 409, "INVALID_TRANSITION");
        check(1, assign, 404, "TECHNICIAN_NOT_FOUND");
    }

    void check(long id, String body, int httpStatus, String code) throws Exception {
        mvc.perform(patch("/tickets/{id}/status", id).contentType(APPLICATION_JSON).content(body))
                .andExpect(status().is(httpStatus))
                .andExpect(jsonPath("$.code").value(code));
    }
}
