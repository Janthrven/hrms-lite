package com.yanzihao.hrms.config;

import com.yanzihao.hrms.dto.DepartmentNode;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * Guards the Redis cache serializer contract: the department tree is stored as
 * a List of DepartmentNode and must round-trip with the same serializer used by
 * the Redis cache manager.
 */
class DepartmentCacheSerializationTest {

    @Test
    void departmentTreeRoundTripsThroughRedisJsonSerializer() {
        DepartmentNode leaf = new DepartmentNode(2L, "RD-BE", "后端组", 1L, 1, new ArrayList<>());
        List<DepartmentNode> children = new ArrayList<>();
        children.add(leaf);
        DepartmentNode root = new DepartmentNode(1L, "HQ", "总部", null, 1, children);
        List<DepartmentNode> tree = new ArrayList<>();
        tree.add(root);

        GenericJackson2JsonRedisSerializer serializer = new GenericJackson2JsonRedisSerializer();
        byte[] bytes = serializer.serialize(tree);
        assertNotNull(bytes);

        Object restored = serializer.deserialize(bytes);
        assertInstanceOf(List.class, restored);
        List<?> restoredTree = (List<?>) restored;
        assertEquals(1, restoredTree.size());
        DepartmentNode restoredRoot = assertInstanceOf(DepartmentNode.class, restoredTree.get(0));
        assertEquals("HQ", restoredRoot.getCode());
        assertEquals("总部", restoredRoot.getName());
        assertNotNull(restoredRoot.getChildren());
        assertEquals(1, restoredRoot.getChildren().size());
        DepartmentNode restoredLeaf = assertInstanceOf(DepartmentNode.class, restoredRoot.getChildren().get(0));
        assertEquals("RD-BE", restoredLeaf.getCode());
    }
}
