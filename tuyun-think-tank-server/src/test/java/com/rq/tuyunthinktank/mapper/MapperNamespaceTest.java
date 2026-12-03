package com.rq.tuyunthinktank.mapper;

import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;

import javax.xml.parsers.DocumentBuilderFactory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class MapperNamespaceTest {

    @Test
    void mapperXmlNamespacesMatchRenamedPackages() throws Exception {
        assertNamespace("generator/mapper/PictureMapper.xml", "com.rq.tuyunthinktank.mapper.PictureMapper");
        assertNamespace("generator/mapper/SpaceUserMapper.xml", "com.rq.tuyunthinktank.mapper.SpaceUserMapper");
        assertNamespace("generator/mapper/UserMapper.xml", "com.rq.tuyunthinktank.mapper.UserMapper");
    }

    private void assertNamespace(String resource, String expected) throws Exception {
        try (var input = new ClassPathResource(resource).getInputStream()) {
            var document = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(input);
            assertEquals(expected, document.getDocumentElement().getAttribute("namespace"));
            assertNotNull(Class.forName(expected));
        }
    }
}