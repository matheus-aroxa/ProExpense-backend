package com.mat.proexpense_backend.repository;

import java.util.UUID;

/** The little we need to know about an account member to write to them. */
public record MemberContact(UUID id, String name, String email) {
}
