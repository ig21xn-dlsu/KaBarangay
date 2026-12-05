package com.itismob.s03.group2.KaBarangay.models;

import org.json.JSONObject;

/** Mirrors the "data" object the API returns for a citizen. */
public class CitizenModel {
    private String id;
    private String firstName;
    private String lastName;
    private String email;
    private boolean active;
    private boolean verified;

    public static CitizenModel fromJson(JSONObject o) {
        CitizenModel c = new CitizenModel();
        if (o == null) return c;
        c.id = o.optString("_id", "");
        c.firstName = o.optString("firstName", "");
        c.lastName = o.optString("lastName", "");
        c.email = o.optString("email", "");
        c.active = o.optBoolean("isActive", true);
        c.verified = o.optBoolean("isVerified", false);
        return c;
    }

    public String getId() { return id; }
    public String getFirstName() { return firstName; }
    public String getLastName() { return lastName; }
    public String getFullName() { return (firstName + " " + lastName).trim(); }
    public String getEmail() { return email; }
    public boolean isActive() { return active; }
    public boolean isVerified() { return verified; }
}
