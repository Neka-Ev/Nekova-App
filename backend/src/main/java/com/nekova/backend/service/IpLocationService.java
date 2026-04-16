package com.nekova.backend.service;

import com.nekova.backend.entity.User;
import com.nekova.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.io.File;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class IpLocationService {

    private static final String UNKNOWN = "未知";
    private static final String[] DEFAULT_XDB_CANDIDATES = {
            "./ip2region.xdb",
            "./backend/src/main/resources/ip2region/ip2region.xdb"
    };

    private final UserRepository userRepository;

    @Value("${app.ip2region.db-path:}")
    private String ip2regionDbPath;

    public String refreshIpLocation(User user, String clientIp) {
        if (user == null) {
            return UNKNOWN;
        }

        boolean changed = false;
        String currentIp = normalizeIp(clientIp);
        if (!isBlank(currentIp) && !Objects.equals(currentIp, user.getIpAddress())) {
            user.setIpAddress(currentIp);
            changed = true;
        }

        String ipForResolve = !isBlank(currentIp) ? currentIp : normalizeIp(user.getIpAddress());
        String cached = normalizeLabel(user.getIpLocation());
        String actual = resolveIpLocation(ipForResolve);

        if (!isBlank(actual) && !Objects.equals(cached, actual)) {
            user.setIpLocation(actual);
            changed = true;
        }

        if (changed) {
            userRepository.save(user);
        }

        String finalLabel = normalizeLabel(user.getIpLocation());
        return finalLabel == null ? UNKNOWN : finalLabel;
    }

    public String normalizeClientLocationLabel(String raw) {
        return normalizeLabel(raw);
    }

    private String resolveIpLocation(String ip) {
        if (isBlank(ip) || isPrivateIp(ip)) {
            return null;
        }

        try {
            String region = searchRegionWithIp2Region(ip);
            return normalizeLabel(extractReadableLocation(region));
        } catch (Exception ignore) {
            return null;
        }
    }

    private String searchRegionWithIp2Region(String ip) {
        String xdbPath = resolveXdbPath();
        if (isBlank(xdbPath)) {
            return null;
        }

        try {
            Class<?> searcherClass = Class.forName("org.lionsoul.ip2region.xdb.Searcher");
            Object searcher = searcherClass.getMethod("newWithFileOnly", String.class).invoke(null, xdbPath);
            try {
                Object result = searcherClass.getMethod("search", String.class).invoke(searcher, ip);
                return result == null ? null : String.valueOf(result);
            } finally {
                try {
                    searcherClass.getMethod("close").invoke(searcher);
                } catch (Exception ignore) {
                    // no-op
                }
            }
        } catch (Exception ignore) {
            return null;
        }
    }

    private String resolveXdbPath() {
        if (!isBlank(ip2regionDbPath)) {
            Path configured = Paths.get(ip2regionDbPath).toAbsolutePath().normalize();
            if (configured.toFile().exists()) {
                return configured.toString();
            }
        }

        try {
            ClassPathResource resource = new ClassPathResource("ip2region/ip2region.xdb");
            if (resource.exists()) {
                File file = resource.getFile();
                if (file.exists()) {
                    return file.getAbsolutePath();
                }
            }
        } catch (Exception ignore) {
            // no-op
        }

        for (String candidate : DEFAULT_XDB_CANDIDATES) {
            Path path = Paths.get(candidate).toAbsolutePath().normalize();
            if (path.toFile().exists()) {
                return path.toString();
            }
        }

        return null;
    }

    private String extractReadableLocation(String regionRaw) {
        if (isBlank(regionRaw)) return null;

        String[] parts = regionRaw.split("\\|");
        if (parts.length >= 3) {
            String province = normalizeProvince(parts[2]);
            if (!isBlank(province)) {
                return province;
            }
        }

        if (parts.length >= 1) {
            String country = normalizeCountry(parts[0]);
            if (!isBlank(country)) {
                return country;
            }
        }

        for (String part : parts) {
            String province = normalizeProvince(part);
            if (!isBlank(province)) {
                return province;
            }
            String country = normalizeCountry(part);
            if (!isBlank(country)) {
                return country;
            }
        }

        String first = firstSegment(regionRaw);
        if (!isBlank(first)) {
            return normalizeLabel(first);
        }

        return null;
    }

    private String normalizeLabel(String raw) {
        if (isBlank(raw)) {
            return null;
        }
        String cleaned = firstSegment(raw);
        if (isBlank(cleaned)) {
            return null;
        }
        String province = normalizeProvince(cleaned);
        if (!isBlank(province)) {
            return province;
        }
        String country = normalizeCountry(cleaned);
        if (!isBlank(country)) {
            return country;
        }
        return cleaned;
    }

    private String normalizeProvince(String raw) {
        if (isBlank(raw)) {
            return null;
        }
        String key = normalizeKey(firstSegment(raw));
        Map<String, String> provinceMap = provinceMap();
        return provinceMap.getOrDefault(key, null);
    }

    private String normalizeCountry(String rawName) {
        String key = normalizeKey(firstNonBlank(rawName));
        Map<String, String> countryMap = countryMap();
        return countryMap.getOrDefault(key, null);
    }

    private Map<String, String> provinceMap() {
        Map<String, String> map = new LinkedHashMap<>();
        map.put("beijing", "北京");
        map.put("tianjin", "天津");
        map.put("shanghai", "上海");
        map.put("chongqing", "重庆");
        map.put("hebei", "河北");
        map.put("shanxi", "山西");
        map.put("shaanxi", "陕西");
        map.put("shannxi", "陕西");
        map.put("liaoning", "辽宁");
        map.put("jilin", "吉林");
        map.put("heilongjiang", "黑龙江");
        map.put("jiangsu", "江苏");
        map.put("zhejiang", "浙江");
        map.put("anhui", "安徽");
        map.put("fujian", "福建");
        map.put("jiangxi", "江西");
        map.put("shandong", "山东");
        map.put("henan", "河南");
        map.put("hubei", "湖北");
        map.put("hunan", "湖南");
        map.put("guangdong", "广东");
        map.put("hainan", "海南");
        map.put("sichuan", "四川");
        map.put("guizhou", "贵州");
        map.put("yunnan", "云南");
        map.put("qinghai", "青海");
        map.put("taiwan", "台湾");
        map.put("hong kong", "香港");
        map.put("hongkong", "香港");
        map.put("macau", "澳门");
        map.put("guangxi", "广西");
        map.put("inner mongolia", "内蒙古");
        map.put("ningxia", "宁夏");
        map.put("xinjiang", "新疆");
        map.put("tibet", "西藏");
        return map;
    }

    private Map<String, String> countryMap() {
        Map<String, String> map = new LinkedHashMap<>();
        map.put("cn", "中国");
        map.put("china", "中国");
        map.put("us", "美国");
        map.put("usa", "美国");
        map.put("united states", "美国");
        map.put("jp", "日本");
        map.put("japan", "日本");
        map.put("kr", "韩国");
        map.put("korea", "韩国");
        map.put("de", "德国");
        map.put("germany", "德国");
        map.put("fr", "法国");
        map.put("france", "法国");
        map.put("uk", "英国");
        map.put("gb", "英国");
        map.put("united kingdom", "英国");
        map.put("ca", "加拿大");
        map.put("canada", "加拿大");
        map.put("au", "澳大利亚");
        map.put("australia", "澳大利亚");
        map.put("sg", "新加坡");
        map.put("singapore", "新加坡");
        map.put("hk", "中国香港");
        map.put("hong kong", "中国香港");
        map.put("mo", "中国澳门");
        map.put("macau", "中国澳门");
        map.put("tw", "中国台湾");
        map.put("taiwan", "中国台湾");
        return map;
    }

    private String firstSegment(String value) {
        if (isBlank(value)) return null;
        String trimmed = value.trim();
        String[] segments = trimmed.split("[/,|\\-]");
        return segments.length > 0 ? segments[0].trim() : trimmed;
    }

    private String normalizeIp(String ip) {
        if (isBlank(ip)) return null;
        String trimmed = ip.trim();
        if (trimmed.contains(",")) {
            trimmed = trimmed.split(",")[0].trim();
        }
        return trimmed;
    }

    private String normalizeKey(String value) {
        if (isBlank(value)) return "";
        return value.trim().toLowerCase(Locale.ROOT).replace("'", "").replace("’", "").replace(".", "").replaceAll("\\s+", " ");
    }

    private String firstNonBlank(String... values) {
        if (values == null) return null;
        for (String value : values) {
            if (!isBlank(value)) {
                return value.trim();
            }
        }
        return null;
    }


    private boolean isPrivateIp(String ip) {
        if (isBlank(ip)) return false;
        String value = ip.trim();
        return value.startsWith("10.")
                || value.startsWith("127.")
                || value.startsWith("192.168.")
                || value.startsWith("0.")
                || value.equals("localhost")
                || value.startsWith("172.16.")
                || value.startsWith("172.17.")
                || value.startsWith("172.18.")
                || value.startsWith("172.19.")
                || value.startsWith("172.2")
                || value.startsWith("172.30.")
                || value.startsWith("172.31.");
    }

    private boolean isBlank(String value) {
        if (value == null) return true;
        String normalized = value.trim().toLowerCase(Locale.ROOT);
        return normalized.isEmpty()
                || UNKNOWN.equals(value.trim())
                || "unknown".equals(normalized)
                || "n/a".equals(normalized)
                || "na".equals(normalized)
                || "null".equals(normalized);
    }
}



