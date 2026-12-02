package lab.billing;

import java.util.List;
import java.util.Map;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

// VULNERABLE A PROPOSITO (laboratorio): SQL por concatenacion y User-Agent a log4j 2.14.1.
@RestController
@RequestMapping("/api/invoices")
public class InvoiceController {

    private static final Logger LOG = LogManager.getLogger(InvoiceController.class);

    private final JdbcTemplate jdbc;

    public InvoiceController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @GetMapping("/search")
    public List<Map<String, Object>> search(@RequestParam String customer,
            @RequestHeader(value = "User-Agent", required = false) String userAgent) {
        LOG.info("search customer={} User-Agent={}", customer, userAgent); // sink Log4Shell
        String sql = "SELECT id, customer, amount, status FROM invoices WHERE customer = '" + customer + "'"; // SQLi
        return jdbc.queryForList(sql);
    }

    @GetMapping("/{id}")
    public Map<String, Object> get(@PathVariable long id,
            @RequestHeader(value = "User-Agent", required = false) String userAgent) {
        LOG.info("get id={} User-Agent={}", id, userAgent); // sink Log4Shell
        List<Map<String, Object>> rows = jdbc.queryForList(
                "SELECT id, customer, amount, status FROM invoices WHERE id = ?", id);
        if (rows.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "invoice not found");
        }
        return rows.get(0);
    }
}
