package com.tvonline.app.model;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

public class Channel implements Serializable {
    public String id;
    public String name;
    public String category;
    public String logo;
    public List<ServerOption> servers = new ArrayList<>();

    public static class ServerOption implements Serializable {
        public String label;
        public String embedId;

        public ServerOption(String label, String embedId) {
            this.label = label;
            this.embedId = embedId;
        }
    }
}
