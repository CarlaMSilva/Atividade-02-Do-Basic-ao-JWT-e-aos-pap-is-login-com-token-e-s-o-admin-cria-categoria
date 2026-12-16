package com.tadsweb3.taskmanager.repository;

import com.tadsweb3.taskmanager.entity.Category;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

// Mesmo padrão do TaskRepository. @Repository é opcional em interfaces do Spring Data (o Spring já as reconhece),
// mas deixa o papel explícito.
@Repository
public interface CategoryRepository extends JpaRepository<Category, Long> {

    boolean existsByName(String name);
}
