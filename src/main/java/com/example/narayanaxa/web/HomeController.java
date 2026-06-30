package com.example.narayanaxa.web;

import com.example.narayanaxa.repository.DatabaseOneStore;
import com.example.narayanaxa.repository.DatabaseTwoStore;
import com.example.narayanaxa.repository.DemoItem;
import com.example.narayanaxa.service.DualWriteCommand;
import com.example.narayanaxa.service.DualWriteService;
import java.util.List;
import java.util.function.Supplier;
import org.springframework.dao.DataAccessException;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.view.RedirectView;
import org.springframework.web.util.HtmlUtils;
import org.springframework.web.util.UriComponentsBuilder;

@Controller
public class HomeController {

    private final DualWriteService dualWriteService;
    private final DatabaseOneStore databaseOneStore;
    private final DatabaseTwoStore databaseTwoStore;

    public HomeController(
            DualWriteService dualWriteService,
            DatabaseOneStore databaseOneStore,
            DatabaseTwoStore databaseTwoStore) {
        this.dualWriteService = dualWriteService;
        this.databaseOneStore = databaseOneStore;
        this.databaseTwoStore = databaseTwoStore;
    }

    @GetMapping(value = "/", produces = MediaType.TEXT_HTML_VALUE)
    @ResponseBody
    public String index(@RequestParam(name = "status", defaultValue = "") String status) {
        RecentItems databaseOneItems = recent(databaseOneStore::findRecent);
        RecentItems databaseTwoItems = recent(databaseTwoStore::findRecent);
        return page(status, databaseOneItems, databaseTwoItems);
    }

    @PostMapping("/submit")
    public RedirectView submit(
            @RequestParam(name = "databaseOneValue") String databaseOneValue,
            @RequestParam(name = "databaseTwoValue") String databaseTwoValue,
            @RequestParam(name = "failAfterFirstInsert", defaultValue = "false") boolean failAfterFirstInsert) {
        String status = "committed";
        try {
            dualWriteService.saveBoth(new DualWriteCommand(
                    databaseOneValue,
                    databaseTwoValue,
                    failAfterFirstInsert));
        } catch (RuntimeException ex) {
            status = "rolled-back";
        }

        String redirectUrl = UriComponentsBuilder.fromPath("/")
                .queryParam("status", status)
                .build()
                .toUriString();
        return new RedirectView(redirectUrl, true);
    }

    private RecentItems recent(Supplier<List<DemoItem>> supplier) {
        try {
            return new RecentItems(supplier.get(), null);
        } catch (DataAccessException ex) {
            return new RecentItems(List.of(), ex.getMostSpecificCause().getMessage());
        }
    }

    private String page(String status, RecentItems databaseOneItems, RecentItems databaseTwoItems) {
        return """
                <!doctype html>
                <html lang="en">
                <head>
                    <meta charset="utf-8">
                    <meta name="viewport" content="width=device-width, initial-scale=1">
                    <title>Narayana XA Demo</title>
                    <style>
                        :root {
                            color-scheme: light;
                            font-family: Inter, ui-sans-serif, system-ui, -apple-system, BlinkMacSystemFont, "Segoe UI", sans-serif;
                            background: #f6f7f9;
                            color: #1f2933;
                        }
                        body { margin: 0; }
                        main {
                            width: min(980px, calc(100vw - 32px));
                            margin: 32px auto;
                        }
                        h1 {
                            font-size: 28px;
                            line-height: 1.2;
                            margin: 0 0 20px;
                        }
                        form, .panel {
                            background: #ffffff;
                            border: 1px solid #d9dee7;
                            border-radius: 8px;
                            padding: 20px;
                            box-shadow: 0 1px 2px rgba(15, 23, 42, 0.06);
                        }
                        form {
                            display: grid;
                            gap: 16px;
                            margin-bottom: 20px;
                        }
                        label {
                            display: grid;
                            gap: 8px;
                            font-weight: 650;
                        }
                        input[type="text"] {
                            width: 100%%;
                            box-sizing: border-box;
                            border: 1px solid #b8c0cc;
                            border-radius: 6px;
                            padding: 10px 12px;
                            font: inherit;
                        }
                        .checkbox {
                            display: flex;
                            align-items: center;
                            gap: 10px;
                            font-weight: 500;
                        }
                        button {
                            width: max-content;
                            border: 0;
                            border-radius: 6px;
                            background: #116466;
                            color: #ffffff;
                            font: inherit;
                            font-weight: 700;
                            padding: 10px 16px;
                            cursor: pointer;
                        }
                        .status {
                            margin: 0 0 16px;
                            padding: 10px 12px;
                            border-radius: 6px;
                            font-weight: 650;
                        }
                        .committed {
                            background: #e6f4ea;
                            color: #174d2b;
                        }
                        .rolled-back {
                            background: #fdecec;
                            color: #7f1d1d;
                        }
                        .grid {
                            display: grid;
                            grid-template-columns: repeat(2, minmax(0, 1fr));
                            gap: 20px;
                        }
                        h2 {
                            margin: 0 0 12px;
                            font-size: 18px;
                        }
                        table {
                            width: 100%%;
                            border-collapse: collapse;
                        }
                        th, td {
                            text-align: left;
                            border-bottom: 1px solid #e5e7eb;
                            padding: 8px 0;
                            vertical-align: top;
                            overflow-wrap: anywhere;
                        }
                        th {
                            font-size: 13px;
                            color: #536171;
                        }
                        .muted { color: #697586; }
                        @media (max-width: 760px) {
                            main { margin: 20px auto; }
                            .grid { grid-template-columns: 1fr; }
                            button { width: 100%%; }
                        }
                    </style>
                </head>
                <body>
                    <main>
                        <h1>Narayana XA Demo</h1>
                        %s
                        <form method="post" action="submit">
                            <label>
                                Database one value
                                <input type="text" name="databaseOneValue" maxlength="250" required>
                            </label>
                            <label>
                                Database two value
                                <input type="text" name="databaseTwoValue" maxlength="250" required>
                            </label>
                            <label class="checkbox">
                                <input type="checkbox" name="failAfterFirstInsert" value="true">
                                Simulate rollback after the first insert
                            </label>
                            <button type="submit">Submit XA transaction</button>
                        </form>
                        <section class="grid">
                            %s
                            %s
                        </section>
                    </main>
                </body>
                </html>
                """.formatted(
                statusMessage(status),
                table("Database one", databaseOneItems),
                table("Database two", databaseTwoItems));
    }

    private String statusMessage(String status) {
        return switch (status) {
            case "committed" -> "<p class=\"status committed\">Committed to both databases.</p>";
            case "rolled-back" -> "<p class=\"status rolled-back\">Rolled back. Database one and database two were not committed.</p>";
            default -> "";
        };
    }

    private String table(String title, RecentItems recentItems) {
        if (recentItems.error() != null) {
            return """
                    <section class="panel">
                        <h2>%s</h2>
                        <p class="muted">%s</p>
                    </section>
                    """.formatted(escape(title), escape(recentItems.error()));
        }

        StringBuilder rows = new StringBuilder();
        for (DemoItem item : recentItems.items()) {
            rows.append("""
                    <tr>
                        <td>%d</td>
                        <td>%s</td>
                        <td>%s</td>
                    </tr>
                    """.formatted(item.id(), escape(item.value()), escape(item.createdAt().toString())));
        }
        if (rows.isEmpty()) {
            rows.append("<tr><td colspan=\"3\" class=\"muted\">No rows yet.</td></tr>");
        }

        return """
                <section class="panel">
                    <h2>%s</h2>
                    <table>
                        <thead>
                            <tr><th>ID</th><th>Value</th><th>Created</th></tr>
                        </thead>
                        <tbody>%s</tbody>
                    </table>
                </section>
                """.formatted(escape(title), rows);
    }

    private String escape(String value) {
        return HtmlUtils.htmlEscape(value);
    }

    private record RecentItems(List<DemoItem> items, String error) {
    }
}
