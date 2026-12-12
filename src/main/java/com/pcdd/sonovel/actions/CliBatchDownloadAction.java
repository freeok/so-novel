package com.pcdd.sonovel.actions;

import cn.hutool.core.convert.Convert;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.lang.Console;
import cn.hutool.core.util.StrUtil;
import com.pcdd.sonovel.core.Crawler;
import com.pcdd.sonovel.model.AppConfig;
import com.pcdd.sonovel.model.SearchResult;
import com.pcdd.sonovel.parser.SearchParser;
import com.pcdd.sonovel.utils.FileUtils;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

import static org.fusesource.jansi.AnsiRenderer.render;

/**
 * 命令行批量下载：读取书单文件，逐本搜索并下载
 *
 * @author KLsingDis
 */
public class CliBatchDownloadAction {

    private static final String DIVIDER = "=".repeat(50);
    private final AppConfig config;
    private final Integer sourceId;
    private final String extName;

    public CliBatchDownloadAction(AppConfig config, Integer sourceId, String extName) {
        this.config = config;
        this.sourceId = sourceId;
        this.extName = extName;
    }

    public record BookLine(String bookName, String author, int lineNo) {
    }

    /**
     * 解析书单：每行“书名 作者”，作者可空；空行和 # 注释跳过
     */
    public static List<BookLine> parseLines(List<String> lines) {
        List<BookLine> books = new ArrayList<>();
        for (int i = 0; i < lines.size(); i++) {
            String line = StrUtil.nullToEmpty(lines.get(i)).strip();
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            String[] parts = line.split("\\s+", 2);
            String bookName = parts[0].strip();
            if (bookName.isEmpty()) {
                continue;
            }
            String author = parts.length > 1 ? parts[1].strip() : "";
            books.add(new BookLine(bookName, author, i + 1));
        }
        return books;
    }

    public void execute(List<BookLine> books) {
        List<BookLine> notFound = new ArrayList<>();
        int success = 0;
        double totalTime = 0;

        for (int i = 0; i < books.size(); i++) {
            BookLine book = books.get(i);
            String logTemplate = StrUtil.format(DIVIDER + " %s 《{}》({}) 进度: {}/{} " + DIVIDER,
                    book.bookName(), book.author(), i + 1, books.size());
            Console.log("\n" + logTemplate.formatted("START"));

            List<SearchResult> results;
            if (sourceId != null) {
                config.setSourceId(sourceId);
                results = new SearchParser(config).parse(book.bookName());
            } else {
                results = AggregatedSearchAction.getSearchResults(book.bookName());
            }

            SearchResult chosen = match(results, book);
            if (chosen == null) {
                notFound.add(book);
                Console.log(render("<== 未找到：《{}》({})", "yellow"), book.bookName(), book.author());
                continue;
            }

            Console.log("<== 已找到：《{}》({}) {}", chosen.getBookName(), chosen.getAuthor(), chosen.getUrl());
            config.setSourceId(chosen.getSourceId());
            config.setExtName(extName);
            totalTime += new Crawler(config).crawl(chosen.getUrl());
            success++;
            Console.log(logTemplate.formatted("END") + "\n");
        }

        if (!notFound.isEmpty()) {
            StringBuilder sb = new StringBuilder();
            for (BookLine book : notFound) {
                sb.append(book.bookName()).append(" ").append(book.author()).append("\n");
            }
            String path = "logs" + File.separator + "批量下载-未找到的书.log";
            FileUtil.writeUtf8String(sb.toString(), FileUtils.toAbsolutePath(path));
            Console.log(render("<== 未找到 {} 本，已写入 {}", "yellow"), notFound.size(),
                    FileUtils.toAbsolutePath(path));
        }

        Console.log(render("<== 批量下载完成！共 {} 本，成功 {} 本，未找到 {} 本，总耗时 {}\n", "green"),
                books.size(), success, notFound.size(),
                DateUtil.formatBetween(Convert.toLong(totalTime * 1000)));
    }

    private static SearchResult match(List<SearchResult> results, BookLine book) {
        String bookName = normalize(book.bookName());
        String author = normalize(book.author());
        for (SearchResult sr : results) {
            if (!bookName.equals(normalize(sr.getBookName()))) {
                continue;
            }
            if (!author.isEmpty() && !author.equals(normalize(sr.getAuthor()))) {
                continue;
            }
            return sr;
        }
        return null;
    }

    private static String normalize(String value) {
        return StrUtil.nullToEmpty(value)
                .replaceAll("^作者[：:]", "")
                .replaceAll("\\s+", "")
                .strip();
    }

}
