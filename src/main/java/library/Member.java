package library;

/** Domain entity: a library member and the late fees they owe, stored in cents. */
public final class Member {
    private final String id;
    private final String name;
    private long owedCents;

    public Member(String id, String name) {
        if (id == null || id.isBlank()) throw new IllegalArgumentException("member id is required");
        this.id = id;
        this.name = name;
    }

    public String id() { return id; }
    public String name() { return name; }
    public long owedCents() { return owedCents; }

    public void addFee(long cents) {
        if (cents < 0) throw new IllegalArgumentException("fee must be 0 or more");
        owedCents += cents;
    }
}
