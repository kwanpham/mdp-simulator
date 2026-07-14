package js.technology.sgbibft2commonlibrary.util;

import lombok.experimental.UtilityClass;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.lang.Nullable;

import java.util.Objects;


@UtilityClass
public class CacheUtils {


    @Nullable
    public Cache.ValueWrapper putIfAbsent(CacheManager cacheManager, String cacheName, Object key, Object value) {
        return Objects.requireNonNull(cacheManager.getCache(cacheName)).putIfAbsent(key, value);
    }

    public static void saveCache(CacheManager cacheManager, String cacheName, Object key, Object value) {
        Objects.requireNonNull(cacheManager.getCache(cacheName)).put(key, value);
    }

    public static void saveCacheKey(CacheManager cacheManager, String cacheName, Object key) {
        Objects.requireNonNull(cacheManager.getCache(cacheName)).put(key, Boolean.TRUE);
    }

    public static boolean isExistCacheKey(CacheManager cacheManager, String cacheName, Object key) {
        Cache cache = cacheManager.getCache(cacheName);
        if (cache == null) {
            return false;
        }
        Cache.ValueWrapper valueWrapper = cache.get(key);
        if (valueWrapper == null) {
            return false;
        }
        return Boolean.TRUE.equals(valueWrapper.get());
    }


    public static Cache.ValueWrapper getCache(CacheManager cacheManager, String cacheName, Object key) {
        return Objects.requireNonNull(cacheManager.getCache(cacheName)).get(key);
    }


}

