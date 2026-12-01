package persistence;

import java.util.List;

public interface Mapper<T> {

    T find(int id);

    List<T> findAll();

    int insert(T obj);

    void update(T obj);

    void delete(int id);
}
