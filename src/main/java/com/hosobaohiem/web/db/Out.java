package com.hosobaohiem.web.db;

/** Tuong duong tham so "out" cua C# (vi du: out string loi). */
public final class Out<T> {
    public T value;

    public Out() {
    }

    public Out(T value) {
        this.value = value;
    }
}
