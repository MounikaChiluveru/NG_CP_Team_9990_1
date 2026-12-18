package com.kindlink.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "categories", uniqueConstraints = {
    @UniqueConstraint(name = "uk_category_name_module", columnNames = {"name", "module_type"})
})
public class Category {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 80)
    private String name;

    @Column(name = "module_type", nullable = false, length = 30)
    private String moduleType; // HELP, SKILL, RESOURCE

    @Column(length = 255)
    private String description;

    @Column(nullable = false)
    private boolean active = true;

    public Category() {}

    public Category(String name, String moduleType, String description) {
        this.name = name;
        this.moduleType = moduleType;
        this.description = description;
        this.active = true;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getModuleType() { return moduleType; }
    public void setModuleType(String moduleType) { this.moduleType = moduleType; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
