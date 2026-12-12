package com.pcdd.sonovel.launcher;

import cn.hutool.core.io.FileUtil;
import cn.hutool.core.lang.Assert;
import cn.hutool.core.lang.Console;
import cn.hutool.core.util.StrUtil;
import com.pcdd.sonovel.actions.CliBatchDownloadAction;
import com.pcdd.sonovel.core.AppConfigLoader;
import com.pcdd.sonovel.core.Crawler;
import com.pcdd.sonovel.model.AppConfig;
import com.pcdd.sonovel.model.Rule;
import com.pcdd.sonovel.model.Rule.Book;
import com.pcdd.sonovel.model.SearchResult;
import com.pcdd.sonovel.parser.BookParser;
import com.pcdd.sonovel.utils.SourceUtils;
import picocli.CommandLine;

import java.io.File;
import java.util.List;

import static org.fusesource.jansi.AnsiRenderer.render;

/**
 * 命令行界面 (Command Line Interface)
 *
 * @author pcdd
 * Created at 2025/7/10
 */
@CommandLine.Command(
        name = "SoNovel",
        mixinStandardHelpOptions = true,
        versionProvider = CliLauncher.VersionProvider.class
)
public class CliLauncher implements Runnable {

    @CommandLine.Option(names = {"--url", "-u"}, description = "书籍详情页链接")
    String bookUrl;
    @CommandLine.Option(names = {"--file", "-f"}, description = "批量书单文件，每行：书名 作者（作者可空）")
    String bookFile;
    @CommandLine.Option(names = {"--source", "-s"}, description = "指定书源 ID（配合 -f 使用）")
    Integer sourceId;
    @CommandLine.Option(names = {"--ext", "-e"}, description = "下载格式，可选值：txt|epub|html|pdf，默认 epub", defaultValue = "epub")
    String extName;

    private static final AppConfig APP_CONFIG = AppConfigLoader.APP_CONFIG;

    /**
     * 全本下载
     */
    @Override
    public void run() {
        Assert.isTrue(StrUtil.isNotEmpty(bookUrl) || StrUtil.isNotEmpty(bookFile),
                "书籍详情页链接或批量书单文件不能为空！");
        Assert.isTrue(!(StrUtil.isNotEmpty(bookUrl) && StrUtil.isNotEmpty(bookFile)),
                "--url 与 --file 不能同时使用！");
        Assert.isTrue(extName.matches("(?i)(txt|epub|html|pdf)"), "下载格式不合法！可选值：txt|epub|html|pdf");

        if (StrUtil.isNotEmpty(bookFile)) {
            File file = new File(bookFile);
            Assert.isTrue(file.exists(), "书单文件不存在：{}", bookFile);
            List<CliBatchDownloadAction.BookLine> books =
                    CliBatchDownloadAction.parseLines(FileUtil.readUtf8Lines(file));
            Assert.notEmpty(books, "书单文件为空或格式不正确！");
            Console.log("批量下载：{} 本，书单：{}，格式：{}", books.size(), file.getAbsolutePath(), extName);
            new CliBatchDownloadAction(APP_CONFIG, sourceId, extName).execute(books);
            return;
        }

        Console.log("下载链接: {}，下载格式: {}", bookUrl, extName);

        Rule rule = SourceUtils.getRule(bookUrl);
        APP_CONFIG.setSourceId(rule.getId());
        APP_CONFIG.setExtName(extName);

        Book book = new BookParser(APP_CONFIG).parse(bookUrl);
        SearchResult sr = SearchResult.builder()
                .url(book.getUrl())
                .bookName(book.getBookName())
                .author(book.getAuthor())
                .latestChapter(book.getLatestChapter())
                .lastUpdateTime(book.getLastUpdateTime())
                .build();
        Console.log("<== {}》({})，正在解析章节目录...", sr.getBookName(), sr.getAuthor());
        new Crawler(APP_CONFIG).crawl(sr.getUrl());
    }

    static class VersionProvider implements CommandLine.IVersionProvider {
        @Override
        public String[] getVersion() {
            return new String[]{render(APP_CONFIG.getVersion(), "green")};
        }
    }

}