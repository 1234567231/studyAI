package com.kaoyan.study.common;

import lombok.Data;

/** 统一接口返回 */
@Data
public class R<T> {
    private int code;
    private String msg;
    private T data;

    public static <T> R<T> ok(T data) {
        R<T> r = new R<>();
        r.setCode(0);
        r.setMsg("ok");
        r.setData(data);
        return r;
    }
    public static <T> R<T> ok() { return ok(null); }
    public static <T> R<T> fail(String msg) {
        R<T> r = new R<>();
        r.setCode(1);
        r.setMsg(msg);
        return r;
    }
}
