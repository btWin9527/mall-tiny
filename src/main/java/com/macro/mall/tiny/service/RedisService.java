package com.macro.mall.tiny.service;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * @author Administrator
 * @description Redis服务接口 （满足可以单独控制redis key的失效时间及其他操作）
 * @date 2026/11/30
 */
public interface RedisService {
  /**
   * save key value with time
   */
  void set(String key, Object value, long time);

  /**
   * save key value
   */
  void set(String key, Object value);

  /**
   * 仅当 key 不存在时写入并设置过期时间（原子 SETNX），返回是否写入成功
   */
  Boolean setIfAbsent(String key, Object value, long time);

  /**
   * get value by key
   */
  Object get(String key);

  /**
   * delete key
   */
  Boolean del(String key);

  /**
   * delete multiple keys
   */
  Boolean del(List<String> keys);

  /**
   * set key expire time
   */
  Boolean expire(String key, long time);

  /**
   * get key expire time
   */
  Long getExpire(String key);

  /**
   * check key exist
   */
  Boolean hasKey(String key);

  /**
   * increment key value
   */
  Long incr(String key, long delta);

  /**
   * decrement key value
   */
  Long decr(String key, long delta);

  /**
   * get key from hash
   */
  Object hGet(String key, String hashKey);

  /**
   * set key to hash with time
   */
  Boolean hSet(String key, String hashKey, Object value, long time);

  /**
   * set key to hash
   */
  void hSet(String key, String hashKey, Object value);

  /**
   * get all key from hash
   */
  Map<Object, Object> hGetAll(String key);

  /**
   * set multiple key to hash with time
   */
  Boolean hSetAll(String key, Map<String, Object> map, long time);

  /**
   * set multiple key to hash
   */
  void hSetAll(String key, Map<String, Object> map);

  /**
   * delete key from hash
   */
  void hDel(String key, Object... hashKey);

  /**
   * check key exist in hash
   */
  Boolean hHasKey(String key, String hashKey);

  /**
   * increment key value in hash
   */
  Long hIncr(String key, String hashKey, Long delta);

  /**
   * decrement key value in hash
   */
  Long hDecr(String key, String hashKey, Long delta);

  /**
   * set key to add
   */
  Long sAdd(String key, Object... values);

  /**
   * set key to add with time
   */
  Long sAdd(String key, long time, Object... values);

  /**
   * get all values from set
   */
  Set<Object> sMembers(String key);

  /**
   * check key from set
   */
  Boolean sIsMember(String key, Object value);

  /**
   * get length from set
   */
  Long sSize(String key);

  /**
   * remove key from set
   */
  Long sRemove(String key, Object... values);

  /**
   * get key from list
   */
  List<Object> lRange(String key, long start, long end);

  /**
   * get length from list
   */
  Long lSize(String key);

  /**
   * get index from list
   */
  Object lIndex(String key, long index);

  /**
   * set key to list
   */
  Long lPush(String key, Object value);

  /**
   * set key to list with time
   */
  Long lPush(String key, Object value, long time);

  /**
   * set key to list
   */
  Long lPushAll(String key, Object... values);

  /**
   * set key to list with time
   */
  Long lPushAll(String key, Long time, Object... values);

  /**
   * remove key from list
   */
  Long lRemove(String key, long count, Object value);
}
