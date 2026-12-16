package com.tadsweb3.taskmanager.entity;

/**
 * Papel do usuário. Guardado como texto no banco (@Enumerated STRING): se fosse o número da posição, reordenar este
 * enum mudaria o papel de todo mundo em silêncio.
 */
public enum Role {
    USER,
    ADMIN
}
