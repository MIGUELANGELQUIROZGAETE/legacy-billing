package lab.billing;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Collections;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

class InvoiceControllerTest {

    @Test
    void searchReturnsRowsFromJdbc() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        List<Map<String, Object>> rows = Collections.singletonList(Collections.<String, Object>singletonMap("id", 1L));
        when(jdbc.queryForList(anyString())).thenReturn(rows);

        assertEquals(rows, new InvoiceController(jdbc).search("ACME", "junit"));
    }
}
