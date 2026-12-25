import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URI;
import java.net.URL;
import java.net.URLClassLoader;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CharsetDecoder;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.sql.Connection;
import java.sql.Driver;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import java.util.zip.ZipFile;

/**
 * 疾风（jffast）本地数据库初始化脚本（JDK 21 单文件源码，免编译运行）。
 *
 * <p>用法（在 jffast 仓库根目录）：</p>
 * <pre>
 *   java deploy/InitDb.java                       # 连接 127.0.0.1:3306（root / test1234），初始化库 jffast
 *   java deploy/InitDb.java --password xxx        # 覆盖口令（也可用环境变量 MYSQL_PASSWORD）
 *   java deploy/InitDb.java --with-demo --with-ai # 同时导入可选的示例模块 / AI 知识库脚本
 * </pre>
 *
 * <p>执行顺序固定为：sql/system_sql.sql → sql/flowable_schema/flowable_mysql_all.sql →
 * sql/system_init_data.sql（可选：demo_all.sql、ai_knowledge.sql）。</p>
 *
 * <p>JDBC 驱动（mysql-connector-j）的查找顺序：
 * {@code -cp} 已带驱动 → {@code --driver-jar} / {@code JFFAST_MYSQL_JDBC_JAR} → {@code deploy/lib/} →
 * {@code ~/.jffast/lib/} → {@code ~/.m2/repository} → 从 Maven 仓库下载到 {@code ~/.jffast/lib/} →
 * 仓库自带 {@code mvnw} 拉取。全部失败时给出明确提示（改用 Docker 路径或 mysql CLI）。</p>
 *
 * <p>只依赖 JDK 标准库；MySQL 驱动在运行时从上述位置之一动态加载。</p>
 */
public class InitDb {

    /** 与根 pom 声明的 Spring Boot 4.1.1 所管理的 mysql-connector-j 版本保持一致。 */
    static final String DEFAULT_CONNECTOR_VERSION = "9.7.0";

    /** 下载驱动的仓库顺序：先官方 Central，再国内常用镜像（可用 JFFAST_MAVEN_REPO 覆盖为自定义仓库）。 */
    static final String[] DEFAULT_MAVEN_REPOS = {
            "https://repo1.maven.org/maven2",
            "https://maven.aliyun.com/repository/public"
    };

    static final String MYSQL_DRIVER_CLASS = "com.mysql.cj.jdbc.Driver";
    static final Pattern DB_NAME_PATTERN = Pattern.compile("[A-Za-z0-9_$]{1,64}");
    static final Pattern VERSION_PATTERN = Pattern.compile("(\\d+(?:\\.\\d+)*)");

    // ------------------------------------------------------------------ 入口

    public static void main(String[] args) {
        int code;
        try {
            code = run(args);
        } catch (UsageException e) {
            System.err.println("[ERROR] " + e.getMessage());
            System.err.println("运行 `java deploy/InitDb.java --help` 查看用法。");
            code = 2;
        } catch (InitException e) {
            System.err.println("[ERROR] " + e.getMessage());
            code = 1;
        } catch (Exception e) {
            System.err.println("[ERROR] 未预期的错误：" + e);
            code = 1;
        }
        System.exit(code);
    }

    static int run(String[] args) throws Exception {
        Options o = Options.parse(args);
        if (o.help) {
            printHelp();
            return 0;
        }

        Path sqlDir = resolveSqlDir(o);
        List<Path> scriptPaths = new ArrayList<>();
        scriptPaths.add(sqlDir.resolve("system_sql.sql"));
        scriptPaths.add(sqlDir.resolve(Path.of("flowable_schema", "flowable_mysql_all.sql")));
        scriptPaths.add(sqlDir.resolve("system_init_data.sql"));
        if (o.withDemo) {
            scriptPaths.add(sqlDir.resolve("demo_all.sql"));
        }
        if (o.withAi) {
            scriptPaths.add(sqlDir.resolve("ai_knowledge.sql"));
        }
        for (Path p : scriptPaths) {
            if (!Files.isRegularFile(p)) {
                throw new InitException("缺少 SQL 文件：" + p + "（请在 jffast 仓库根目录执行，或用 --sql-dir 指定 sql 目录）");
            }
        }

        // 先把所有 SQL 读入并按 MySQL 词法拆成语句：文件编码 / 语法问题在连库前就暴露
        List<Script> scripts = new ArrayList<>();
        for (Path p : scriptPaths) {
            String text = readUtf8(p);
            List<SqlStmt> stmts = splitStatements(text, p);
            scripts.add(new Script(p, stmts));
        }

        DriverHandle driver = loadDriver(o, sqlDir);
        System.out.println("[driver] " + driver.origin);

        String jdbcUrl = buildServerUrl(o);
        Properties props = new Properties();
        props.setProperty("user", o.user);
        props.setProperty("password", o.password);

        Connection conn;
        try {
            conn = driver.connect(jdbcUrl, props);
        } catch (SQLException e) {
            throw new InitException("无法连接 MySQL（" + o.host + ":" + o.port + "，用户 " + o.user + "）："
                    + e.getMessage()
                    + "\n  请确认：MySQL 已启动；端口正确；口令正确（--password 或环境变量 MYSQL_PASSWORD，"
                    + "默认 test1234，与仓库 docker-compose.yml 一致）。");
        }

        long startedAt = System.nanoTime();
        try (conn) {
            System.out.println("[conn] 已连接 " + o.host + ":" + o.port + "（" + serverVersion(conn) + "）");
            prepareDatabase(conn, o);
            ensureEmpty(conn, o);

            int totalStatements = 0;
            for (int i = 0; i < scripts.size(); i++) {
                Script s = scripts.get(i);
                String name = sqlDir.relativize(s.path).toString().replace('\\', '/');
                System.out.printf("[%d/%d] %s：%d 条语句 ...%n", i + 1, scripts.size(), name, s.statements.size());
                long fileStart = System.nanoTime();
                executeScript(conn, s, name);
                totalStatements += s.statements.size();
                System.out.printf("       完成（%.2fs）%n", (System.nanoTime() - fileStart) / 1e9);
            }

            printSummary(conn, o, scripts.size(), totalStatements, (System.nanoTime() - startedAt) / 1e9);
        }
        return 0;
    }

    // ------------------------------------------------------------------ 参数

    static final class Options {
        String host;
        int port;
        String user;
        String password;
        String db;
        boolean withDemo;
        boolean withAi;
        boolean help;
        Path sqlDir;
        String driverJar;

        static Options parse(String[] args) {
            Options o = new Options();
            o.host = envOrDefault("MYSQL_HOST", "127.0.0.1");
            o.port = parseInt(envOrDefault("MYSQL_PORT", "3306"), "MYSQL_PORT / --port");
            o.user = envOrDefault("MYSQL_USER", "root");
            o.password = envOrDefault("MYSQL_PASSWORD", "test1234");
            o.db = envOrDefault("MYSQL_DB", "jffast");
            o.driverJar = nonEmpty(System.getenv("JFFAST_MYSQL_JDBC_JAR"));

            for (int i = 0; i < args.length; i++) {
                String a = args[i];
                String key = a;
                String inline = null;
                int eq = a.indexOf('=');
                if (a.startsWith("--") && eq > 0) {
                    key = a.substring(0, eq);
                    inline = a.substring(eq + 1);
                }
                switch (key) {
                    case "--help", "-h" -> o.help = true;
                    case "--with-demo" -> o.withDemo = true;
                    case "--with-ai" -> o.withAi = true;
                    case "--host" -> o.host = value(args, inline, i++, key);
                    case "--port" -> o.port = parseInt(value(args, inline, i++, key), key);
                    case "--user" -> o.user = value(args, inline, i++, key);
                    case "--password" -> o.password = value(args, inline, i++, key);
                    case "--db" -> o.db = value(args, inline, i++, key);
                    case "--sql-dir" -> o.sqlDir = Paths.get(value(args, inline, i++, key));
                    case "--driver-jar" -> o.driverJar = value(args, inline, i++, key);
                    default -> throw new UsageException("未知参数：" + a);
                }
            }
            if (!DB_NAME_PATTERN.matcher(o.db).matches()) {
                throw new UsageException("数据库名只允许字母、数字、下划线和 $：" + o.db);
            }
            if (o.port < 1 || o.port > 65535) {
                throw new UsageException("端口不合法：" + o.port);
            }
            return o;
        }
    }

    private static String value(String[] args, String inline, int i, String key) {
        if (inline != null) {
            return inline;
        }
        if (i + 1 >= args.length) {
            throw new UsageException("参数 " + key + " 缺少取值");
        }
        return args[i + 1];
    }

    private static String envOrDefault(String name, String def) {
        String v = System.getenv(name);
        return (v == null || v.isEmpty()) ? def : v;
    }

    private static String nonEmpty(String v) {
        return (v == null || v.isEmpty()) ? null : v;
    }

    private static int parseInt(String v, String what) {
        try {
            return Integer.parseInt(v.trim());
        } catch (NumberFormatException e) {
            throw new UsageException(what + " 不是合法数字：" + v);
        }
    }

    static void printHelp() {
        System.out.println("""
                jffast 本地数据库初始化（JDK 21 单文件源码，免编译运行）

                用法（在 jffast 仓库根目录）：
                  java deploy/InitDb.java [选项]

                选项：
                  --host <host>        MySQL 主机（默认：环境变量 MYSQL_HOST，否则 127.0.0.1）
                  --port <port>        MySQL 端口（默认：环境变量 MYSQL_PORT，否则 3306）
                  --user <user>        MySQL 用户（默认：环境变量 MYSQL_USER，否则 root）
                  --password <pwd>     MySQL 口令（默认：环境变量 MYSQL_PASSWORD，否则 test1234）
                  --db <name>          目标数据库名（默认：环境变量 MYSQL_DB，否则 jffast；不存在则自动创建 utf8mb4 库）
                  --with-demo          同时导入示例模块脚本 sql/demo_all.sql
                  --with-ai            同时导入 AI 知识库脚本 sql/ai_knowledge.sql
                  --sql-dir <dir>      SQL 目录（默认：当前目录下的 sql）
                  --driver-jar <jar>   mysql-connector-j 的 jar 路径（也可用环境变量 JFFAST_MYSQL_JDBC_JAR）
                  -h, --help           显示本帮助

                执行顺序（固定）：
                  1. sql/system_sql.sql
                  2. sql/flowable_schema/flowable_mysql_all.sql   （Flowable 表：必须在首次启动前导入）
                  3. sql/system_init_data.sql
                  4. sql/demo_all.sql                            （仅 --with-demo）
                  5. sql/ai_knowledge.sql                        （仅 --with-ai）

                说明：
                  - 库中已有表时视为已初始化，脚本拒绝重复执行（Flowable 建表脚本非幂等）。
                    需要重来时请先手动删除该库，或换一个 --db 库名。
                  - JDBC 驱动按以下顺序查找：-cp 已带驱动 → --driver-jar / JFFAST_MYSQL_JDBC_JAR →
                    deploy/lib/ → ~/.jffast/lib/ → ~/.m2/repository → 从 Maven 仓库下载到 ~/.jffast/lib/ →
                    仓库自带 mvnw 拉取。也可用环境变量 JFFAST_MAVEN_REPO 指定优先下载仓库。
                  - 不想由脚本管驱动/库时，可直接用 mysql 客户端（固定 utf8mb4）逐个导入：
                      mysql --default-character-set=utf8mb4 -h 127.0.0.1 -uroot -p jffast < sql/system_sql.sql
                """);
    }

    // ------------------------------------------------------------------ 路径

    static Path resolveSqlDir(Options o) {
        Path dir;
        if (o.sqlDir != null) {
            dir = o.sqlDir.toAbsolutePath().normalize();
        } else {
            dir = Paths.get("").toAbsolutePath().resolve("sql");
            if (!Files.isRegularFile(dir.resolve("system_sql.sql"))) {
                // 兼容从 deploy/ 目录内执行：../sql
                Path alt = Paths.get("").toAbsolutePath().resolve("..").resolve("sql").normalize();
                if (Files.isRegularFile(alt.resolve("system_sql.sql"))) {
                    dir = alt;
                }
            }
        }
        if (!Files.isRegularFile(dir.resolve("system_sql.sql"))) {
            throw new InitException("找不到 SQL 目录：" + dir + "（缺少 system_sql.sql）。请在 jffast 仓库根目录执行，"
                    + "或用 --sql-dir 指定 sql 目录。");
        }
        return dir;
    }

    static Path repoRoot(Path sqlDir) {
        Path p = sqlDir.getParent();
        return p == null ? sqlDir : p;
    }

    // ------------------------------------------------------------------ 驱动

    static final class DriverHandle {
        final Driver driver;
        final String origin;

        DriverHandle(Driver driver, String origin) {
            this.driver = driver;
            this.origin = origin;
        }

        Connection connect(String url, Properties props) throws SQLException {
            Connection c = driver.connect(url, props);
            if (c == null) {
                throw new SQLException("驱动不接受该 JDBC URL：" + url);
            }
            return c;
        }
    }

    static DriverHandle loadDriver(Options o, Path sqlDir) throws Exception {
        // 1) -cp 已带驱动（java -cp mysql-connector-j-x.jar deploy/InitDb.java ...）
        try {
            Class<?> c = Class.forName(MYSQL_DRIVER_CLASS);
            Driver d = (Driver) c.getDeclaredConstructor().newInstance();
            return new DriverHandle(d, "classpath（-cp 已包含 mysql-connector-j）");
        } catch (ClassNotFoundException ignored) {
            // 继续按 jar 路径解析
        }

        Path jar = locateOrFetchJar(o, sqlDir);
        URLClassLoader loader = new URLClassLoader(new URL[]{jar.toUri().toURL()}, ClassLoader.getPlatformClassLoader());
        Class<?> c = Class.forName(MYSQL_DRIVER_CLASS, true, loader);
        Driver d = (Driver) c.getDeclaredConstructor().newInstance();
        return new DriverHandle(d, "jar: " + jar);
    }

    static Path locateOrFetchJar(Options o, Path sqlDir) throws Exception {
        // 2) 显式指定（--driver-jar / JFFAST_MYSQL_JDBC_JAR）
        if (o.driverJar != null) {
            Path p = Paths.get(o.driverJar).toAbsolutePath().normalize();
            if (!Files.isRegularFile(p)) {
                throw new InitException("指定的 JDBC 驱动不存在：" + p);
            }
            verifyDriverJar(p);
            return p;
        }

        Path repoRoot = repoRoot(sqlDir);
        Path deployLib = repoRoot.resolve("deploy").resolve("lib");
        Path userHome = Paths.get(System.getProperty("user.home", "."));
        Path userLib = userHome.resolve(".jffast").resolve("lib");
        Path m2 = userHome.resolve(".m2").resolve("repository").resolve("com").resolve("mysql").resolve("mysql-connector-j");

        // 3) deploy/lib/（可手动放 jar，也可由下面下载/拷贝进入）
        Path fromDeployLib = findConnectorJar(deployLib);
        if (fromDeployLib != null) {
            return fromDeployLib;
        }

        // 4) ~/.jffast/lib/（脚本自己的缓存目录）
        Path fromUserLib = findConnectorJar(userLib);
        if (fromUserLib != null) {
            return fromUserLib;
        }

        // 5) ~/.m2/repository（跑过 mvn / mvnw 就有）
        Path fromM2 = findNewestM2Jar(m2);
        if (fromM2 != null) {
            return fromM2;
        }

        // 6) 从 Maven 仓库下载（版本与 Spring Boot BOM 管理的 mysql-connector-j 一致）
        String version = envOrDefault("JFFAST_MYSQL_CONNECTOR_VERSION", DEFAULT_CONNECTOR_VERSION);
        System.out.println("[driver] 本地未找到 mysql-connector-j，尝试下载 " + version + " 到 " + userLib + " ...");
        Path downloaded = tryDownload(version, userLib);
        if (downloaded != null) {
            return downloaded;
        }

        // 7) 仓库自带 mvnw 拉取（公司私服 / 代理场景下通常能通）
        Path byMvnw = tryMvnw(repoRoot, version, userLib);
        if (byMvnw != null) {
            return byMvnw;
        }

        throw new InitException("未找到可用的 MySQL JDBC 驱动（mysql-connector-j），且自动下载失败。\n"
                + "  可任选一种方式继续：\n"
                + "  a) 手动下载 mysql-connector-j-" + version + ".jar（Maven 坐标 com.mysql:mysql-connector-j:" + version + "），\n"
                + "     放到 " + deployLib + " 或 " + userLib + "，或运行：\n"
                + "       java deploy/InitDb.java --driver-jar <jar路径> ...\n"
                + "  b) 在仓库根目录先跑 mvnw package（构建过程会把驱动下载到 ~/.m2），再重跑本脚本；\n"
                + "  c) 改用 Docker 路径（MySQL/Redis/后端/前端全部容器化）：见 docs/quickstart.md 的 Docker 一节；\n"
                + "  d) 用 mysql 客户端兜底导 SQL（固定 utf8mb4，按顺序）：\n"
                + "       mysql --default-character-set=utf8mb4 -h " + o.host + " -P " + o.port + " -u" + o.user + " -p " + o.db + " < sql/system_sql.sql\n"
                + "       mysql --default-character-set=utf8mb4 -h " + o.host + " -P " + o.port + " -u" + o.user + " -p " + o.db + " < sql/flowable_schema/flowable_mysql_all.sql\n"
                + "       mysql --default-character-set=utf8mb4 -h " + o.host + " -P " + o.port + " -u" + o.user + " -p " + o.db + " < sql/system_init_data.sql");
    }

    /** 在目录下找 mysql-connector-j-<ver>.jar（排除 sources / javadoc），返回版本最高的那个。 */
    static Path findConnectorJar(Path dir) throws IOException {
        if (!Files.isDirectory(dir)) {
            return null;
        }
        try (Stream<Path> s = Files.list(dir)) {
            return s.filter(Files::isRegularFile)
                    .filter(p -> {
                        String n = p.getFileName().toString().toLowerCase(Locale.ROOT);
                        return n.startsWith("mysql-connector-j-") && n.endsWith(".jar")
                                && !n.endsWith("-sources.jar") && !n.endsWith("-javadoc.jar");
                    })
                    .max(Comparator.comparing(p -> versionOf(p.getFileName().toString())))
                    .orElse(null);
        }
    }

    /** 在 ~/.m2/repository/com/mysql/mysql-connector-j 下找各版本子目录里的主 jar，返回版本最高的。 */
    static Path findNewestM2Jar(Path m2Root) throws IOException {
        if (!Files.isDirectory(m2Root)) {
            return null;
        }
        List<Path> jars = new ArrayList<>();
        try (Stream<Path> vers = Files.list(m2Root)) {
            vers.filter(Files::isDirectory).forEach(dir -> {
                try (Stream<Path> fs = Files.list(dir)) {
                    fs.filter(Files::isRegularFile).forEach(p -> {
                        String n = p.getFileName().toString().toLowerCase(Locale.ROOT);
                        if (n.startsWith("mysql-connector-j-") && n.endsWith(".jar")
                                && !n.endsWith("-sources.jar") && !n.endsWith("-javadoc.jar")) {
                            jars.add(p);
                        }
                    });
                } catch (IOException ignored) {
                    // 单个版本目录读失败不影响其他版本
                }
            });
        }
        return jars.stream()
                .max(Comparator.comparing(p -> versionOf(p.getFileName().toString())))
                .orElse(null);
    }

    /** 把文件名里的版本号规范化成可按字典序比较的字符串（每段补齐 6 位，如 9.7.0 -> 000009.000007.000000）。 */
    static String versionOf(String fileName) {
        Matcher m = VERSION_PATTERN.matcher(fileName.replaceAll("(?i)mysql-connector-j-?", ""));
        if (!m.find()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (String p : m.group(1).split("\\.")) {
            if (sb.length() > 0) {
                sb.append('.');
            }
            String digits = p.replaceFirst("^0+(?=\\d)", "");
            sb.append("0".repeat(Math.max(0, 6 - digits.length()))).append(digits);
        }
        return sb.toString();
    }

    static Path tryDownload(String version, Path targetDir) {
        String rel = "com/mysql/mysql-connector-j/" + version + "/mysql-connector-j-" + version + ".jar";
        List<String> repos = new ArrayList<>();
        String custom = nonEmpty(System.getenv("JFFAST_MAVEN_REPO"));
        if (custom != null) {
            for (String r : custom.split(",")) {
                String t = r.trim();
                if (!t.isEmpty()) {
                    repos.add(t.endsWith("/") ? t.substring(0, t.length() - 1) : t);
                }
            }
        }
        repos.addAll(List.of(DEFAULT_MAVEN_REPOS));

        Path target = targetDir.resolve("mysql-connector-j-" + version + ".jar");
        HttpClient client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(8))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
        for (String repo : repos) {
            String url = repo + "/" + rel;
            Path tmp = null;
            try {
                Files.createDirectories(targetDir);
                tmp = Files.createTempFile(targetDir, "connector-", ".jar.part");
                HttpRequest req = HttpRequest.newBuilder(URI.create(url))
                        .timeout(Duration.ofSeconds(60))
                        .GET()
                        .build();
                HttpResponse<InputStream> resp = client.send(req, HttpResponse.BodyHandlers.ofInputStream());
                if (resp.statusCode() != 200) {
                    resp.body().close();
                    System.out.println("[driver]   " + repo + " 返回 HTTP " + resp.statusCode() + "，换下一个源");
                    Files.deleteIfExists(tmp);
                    continue;
                }
                try (InputStream in = resp.body(); OutputStream out = Files.newOutputStream(tmp)) {
                    in.transferTo(out);
                }
                verifyDriverJar(tmp);
                Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING);
                System.out.println("[driver]   已下载：" + url);
                return target;
            } catch (Exception e) {
                System.out.println("[driver]   " + repo + " 下载失败：" + shortMessage(e));
                if (tmp != null) {
                    try {
                        Files.deleteIfExists(tmp);
                    } catch (IOException ignored) {
                        // 清理临时文件失败无碍
                    }
                }
            }
        }
        return null;
    }

    static Path tryMvnw(Path repoRoot, String version, Path targetDir) {
        boolean windows = System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win");
        Path mvnw = repoRoot.resolve(windows ? "mvnw.cmd" : "mvnw");
        if (!Files.isRegularFile(mvnw)) {
            return null;
        }
        System.out.println("[driver] 尝试用仓库自带 mvnw 拉取 mysql-connector-j:" + version + " ...");
        List<String> cmd = new ArrayList<>();
        if (windows) {
            cmd.add("cmd");
            cmd.add("/c");
        }
        cmd.add(mvnw.toAbsolutePath().toString());
        cmd.add("-q");
        cmd.add("org.apache.maven.plugins:maven-dependency-plugin:3.8.1:copy");
        cmd.add("-Dartifact=com.mysql:mysql-connector-j:" + version);
        cmd.add("-DoutputDirectory=" + targetDir.toAbsolutePath());
        try {
            Files.createDirectories(targetDir);
            Process p = new ProcessBuilder(cmd).directory(repoRoot.toFile()).redirectErrorStream(true).start();
            try (InputStream in = p.getInputStream()) {
                in.transferTo(OutputStream.nullOutputStream());
            }
            boolean done = p.waitFor(180, java.util.concurrent.TimeUnit.SECONDS);
            if (!done) {
                p.destroyForcibly();
                System.out.println("[driver]   mvnw 超时（180s）");
                return null;
            }
            if (p.exitValue() != 0) {
                System.out.println("[driver]   mvnw 退出码 " + p.exitValue());
                return null;
            }
            Path jar = targetDir.resolve("mysql-connector-j-" + version + ".jar");
            if (Files.isRegularFile(jar)) {
                verifyDriverJar(jar);
                return jar;
            }
        } catch (Exception e) {
            System.out.println("[driver]   mvnw 拉取失败：" + shortMessage(e));
        }
        return null;
    }

    /** 校验文件确实是可用的驱动 jar（含 com/mysql/cj/jdbc/Driver.class），避免把错误页当 jar 加载。 */
    static void verifyDriverJar(Path jar) throws InitException {
        try (ZipFile zip = new ZipFile(jar.toFile())) {
            if (zip.getEntry("com/mysql/cj/jdbc/Driver.class") == null) {
                throw new InitException("不是有效的 mysql-connector-j 驱动 jar（缺少 com/mysql/cj/jdbc/Driver.class）：" + jar);
            }
        } catch (IOException e) {
            throw new InitException("不是有效的 jar 文件：" + jar + "（" + e.getMessage() + "）");
        }
    }

    // ------------------------------------------------------------------ 连接与建库

    static String buildServerUrl(Options o) {
        String host = o.host;
        if (host.contains(":") && !host.startsWith("[")) {
            host = "[" + host + "]"; // IPv6
        }
        return "jdbc:mysql://" + host + ":" + o.port + "/"
                + "?useUnicode=true&characterEncoding=UTF-8&connectionCollation=utf8mb4_general_ci"
                + "&sslMode=DISABLED&allowPublicKeyRetrieval=true&serverTimezone=Asia/Shanghai"
                + "&connectTimeout=10000&socketTimeout=600000";
    }

    static String serverVersion(Connection conn) {
        try {
            String v = conn.getMetaData().getDatabaseProductVersion();
            return "MySQL " + v;
        } catch (SQLException e) {
            return "MySQL";
        }
    }

    static void prepareDatabase(Connection conn, Options o) throws SQLException {
        boolean exists;
        String charset = null;
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT DEFAULT_CHARACTER_SET_NAME FROM information_schema.SCHEMATA WHERE SCHEMA_NAME = ?")) {
            ps.setString(1, o.db);
            try (ResultSet rs = ps.executeQuery()) {
                exists = rs.next();
                if (exists) {
                    charset = rs.getString(1);
                }
            }
        }
        if (!exists) {
            try (Statement st = conn.createStatement()) {
                st.execute("CREATE DATABASE `" + o.db + "` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci");
            }
            System.out.println("[db] 已创建数据库 `" + o.db + "`（utf8mb4 / utf8mb4_general_ci）");
        } else if (!"utf8mb4".equalsIgnoreCase(charset)) {
            System.out.println("[WARN] 数据库 `" + o.db + "` 的默认字符集是 " + charset
                    + "（建议 utf8mb4）；各表字符集以建表语句为准");
        }
        if (!conn.getCatalog().equals(o.db)) {
            conn.setCatalog(o.db);
        }
        try (Statement st = conn.createStatement()) {
            st.execute("SET NAMES utf8mb4");
        }
    }

    static void ensureEmpty(Connection conn, Options o) throws SQLException {
        int tables = queryInt(conn, "SELECT COUNT(*) FROM information_schema.TABLES WHERE TABLE_SCHEMA = ?", o.db);
        if (tables == 0) {
            return;
        }
        List<String> sample = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT TABLE_NAME FROM information_schema.TABLES WHERE TABLE_SCHEMA = ? ORDER BY TABLE_NAME LIMIT 5")) {
            ps.setString(1, o.db);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    sample.add(rs.getString(1));
                }
            }
        }
        throw new InitException("数据库 `" + o.db + "` 已有 " + tables + " 张表（如 " + String.join(", ", sample)
                + " ...），判定为已初始化，本次不执行。\n"
                + "  Flowable 建表脚本与部分种子不是幂等的，重复导入会报错或产生脏数据。\n"
                + "  如需重新初始化：请先手动删除该库（DROP DATABASE `" + o.db + "`）或换一个库名（--db <新库名>）；\n"
                + "  若只是想确认数据是否已导好，直接启动后端即可（见 docs/quickstart.md）。");
    }

    static int queryInt(Connection conn, String sql, String arg) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, arg);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    static int queryScalar(Connection conn, String sql) throws SQLException {
        try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    // ------------------------------------------------------------------ 执行 SQL

    static void executeScript(Connection conn, Script script, String displayName) {
        try (Statement st = conn.createStatement()) {
            int idx = 0;
            for (SqlStmt sqlStmt : script.statements) {
                idx++;
                try {
                    st.execute(sqlStmt.sql);
                } catch (SQLException e) {
                    throw new InitException("导入 " + displayName + " 失败\n"
                            + "  第 " + idx + "/" + script.statements.size() + " 条语句（文件第 " + sqlStmt.line + " 行起）：\n"
                            + "    " + preview(sqlStmt.sql) + "\n"
                            + "  MySQL 错误：" + e.getMessage()
                            + (e.getSQLState() != null ? "（SQLState=" + e.getSQLState() + "，code=" + e.getErrorCode() + "）" : "")
                            + "\n  已中止，后续语句与文件未执行。修复后请先 DROP DATABASE `" + conn.getCatalog() + "` 再重跑。");
                }
            }
        } catch (SQLException e) {
            throw new InitException("执行 " + displayName + " 时出错：" + e.getMessage());
        }
    }

    static String preview(String sql) {
        String s = sql.replaceAll("\\s+", " ").trim();
        return s.length() <= 200 ? s : s.substring(0, 200) + " ...";
    }

    static void printSummary(Connection conn, Options o, int files, int statements, double seconds) throws SQLException {
        int tables = queryInt(conn, "SELECT COUNT(*) FROM information_schema.TABLES WHERE TABLE_SCHEMA = ?", o.db);
        int actTables = queryInt(conn,
                "SELECT COUNT(*) FROM information_schema.TABLES WHERE TABLE_SCHEMA = ? AND TABLE_NAME LIKE 'ACT\\_%'", o.db);
        int menus = queryScalar(conn, "SELECT COUNT(*) FROM sys_menu");
        System.out.println();
        System.out.printf("[OK] 初始化完成：%d 个文件 / %d 条语句，耗时 %.2fs%n", files, statements, seconds);
        System.out.printf("     数据库 %s：%d 张表（其中 ACT_* %d 张），sys_menu %d 条%n", o.db, tables, actTables, menus);
        System.out.println("     下一步：编译并启动后端（mvn clean install -DskipTests，见 docs/quickstart.md）");
    }

    // ------------------------------------------------------------------ SQL 拆分

    static final class SqlStmt {
        final String sql;
        final int line;

        SqlStmt(String sql, int line) {
            this.sql = sql;
            this.line = line;
        }
    }

    static final class Script {
        final Path path;
        final List<SqlStmt> statements;

        Script(Path path, List<SqlStmt> statements) {
            this.path = path;
            this.statements = statements;
        }
    }

    /**
     * 按 MySQL 词法把脚本拆成单条语句：识别单引号 / 双引号 / 反引号字符串（含反斜杠转义与双写转义）、
     * 行注释（-- 后跟空白、#）和块注释（斜杠星号 到 星号斜杠），注释不进入语句正文；语句以分号结束。
     * 不支持 DELIMITER（遇到即报错，当前仓库 SQL 不含存储过程 / 触发器）。
     */
    static List<SqlStmt> splitStatements(String text, Path file) {
        List<SqlStmt> out = new ArrayList<>();
        StringBuilder buf = new StringBuilder();
        int n = text.length();
        int line = 1;
        int stmtStartLine = 0;
        boolean hasCode = false;
        int i = 0;
        while (i < n) {
            char c = text.charAt(i);
            char next = i + 1 < n ? text.charAt(i + 1) : '\0';

            // 行注释：-- 后必须跟空白 / 控制字符 / 结尾（与 MySQL 规则一致），或 #
            if ((c == '-' && next == '-'
                    && (i + 2 >= n || Character.isWhitespace(text.charAt(i + 2)) || Character.isISOControl(text.charAt(i + 2))))
                    || c == '#') {
                while (i < n && text.charAt(i) != '\n') {
                    i++;
                }
                continue;
            }
            // 块注释：/* ... */（含 MySQL 条件注释 /*! ... */：整体当注释跳过）
            if (c == '/' && next == '*') {
                int startLine = line;
                i += 2;
                boolean closed = false;
                while (i < n) {
                    char d = text.charAt(i);
                    if (d == '\n') {
                        line++;
                    }
                    if (d == '*' && i + 1 < n && text.charAt(i + 1) == '/') {
                        i += 2;
                        closed = true;
                        break;
                    }
                    i++;
                }
                if (!closed) {
                    throw new InitException("解析 " + file + " 失败：第 " + startLine + " 行的块注释未闭合");
                }
                continue;
            }
            // 引号体：原样保留
            if (c == '\'' || c == '"' || c == '`') {
                char q = c;
                int startLine = line;
                if (!hasCode) {
                    hasCode = true;
                    stmtStartLine = line;
                }
                buf.append(c);
                i++;
                boolean closed = false;
                while (i < n) {
                    char d = text.charAt(i);
                    if (d == '\n') {
                        line++;
                    }
                    if (d == '\\' && q != '`' && i + 1 < n) {
                        buf.append(d).append(text.charAt(i + 1));
                        i += 2;
                        continue;
                    }
                    if (d == q) {
                        if (i + 1 < n && text.charAt(i + 1) == q) {
                            // 双写转义：'' / "" / ``
                            buf.append(d).append(d);
                            i += 2;
                            continue;
                        }
                        buf.append(d);
                        i++;
                        closed = true;
                        break;
                    }
                    buf.append(d);
                    i++;
                }
                if (!closed) {
                    throw new InitException("解析 " + file + " 失败：第 " + startLine + " 行的引号未闭合");
                }
                continue;
            }
            // 语句结束
            if (c == ';') {
                String s = buf.toString().trim();
                if (hasCode && !s.isEmpty()) {
                    checkDelimiter(s, file, stmtStartLine);
                    out.add(new SqlStmt(s, stmtStartLine));
                }
                buf.setLength(0);
                hasCode = false;
                stmtStartLine = 0;
                i++;
                continue;
            }
            if (c == '\n') {
                line++;
                if (hasCode) {
                    buf.append(c);
                }
                i++;
                continue;
            }
            if (!Character.isWhitespace(c)) {
                if (!hasCode) {
                    hasCode = true;
                    stmtStartLine = line;
                }
                buf.append(c);
            } else if (hasCode) {
                buf.append(c);
            }
            i++;
        }
        String rest = buf.toString().trim();
        if (hasCode && !rest.isEmpty()) {
            checkDelimiter(rest, file, stmtStartLine);
            out.add(new SqlStmt(rest, stmtStartLine));
        }
        return out;
    }

    static void checkDelimiter(String stmt, Path file, int line) {
        String head = stmt.length() > 20 ? stmt.substring(0, 20) : stmt;
        if (head.trim().toUpperCase(Locale.ROOT).startsWith("DELIMITER ")) {
            throw new InitException("解析 " + file + " 失败：第 " + line + " 行使用了 DELIMITER，当前脚本不支持存储过程/触发器");
        }
    }

    static String readUtf8(Path p) {
        byte[] bytes;
        try {
            bytes = Files.readAllBytes(p);
        } catch (IOException e) {
            throw new InitException("读取失败：" + p + "（" + e.getMessage() + "）");
        }
        CharsetDecoder dec = StandardCharsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT);
        String text;
        try {
            text = dec.decode(ByteBuffer.wrap(bytes)).toString();
        } catch (CharacterCodingException e) {
            throw new InitException("文件不是合法的 UTF-8 编码：" + p);
        }
        if (!text.isEmpty() && text.charAt(0) == '\uFEFF') {
            text = text.substring(1);
        }
        return text;
    }

    // ------------------------------------------------------------------ 异常

    static final class UsageException extends RuntimeException {
        UsageException(String message) {
            super(message);
        }
    }

    static final class InitException extends RuntimeException {
        InitException(String message) {
            super(message);
        }
    }

    private static String shortMessage(Throwable e) {
        String m = e.getMessage();
        return e.getClass().getSimpleName() + (m == null ? "" : ": " + m);
    }
}