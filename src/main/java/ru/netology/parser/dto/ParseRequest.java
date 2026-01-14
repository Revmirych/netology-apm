package ru.netology.parser.dto;

import java.util.List;

public class ParseRequest {
    private List<String> urls;
    private List<String> sources; // hh.ru, superjob, habr

    public ParseRequest() {
    }

    public List<String> getUrls() {
        return urls;
    }

    public void setUrls(List<String> urls) {
        this.urls = urls;
    }

    public List<String> getSources() {
        return sources;
    }

    public void setSources(List<String> sources) {
        this.sources = sources;
    }
}
