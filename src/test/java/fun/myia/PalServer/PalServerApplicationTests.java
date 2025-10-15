package fun.myia.PalServer;

import fun.myia.pal.server.PalServerApplication;
import fun.myia.pal.server.entity.dify.DifyMessage;
import fun.myia.pal.server.repository.dify.DifyMessageRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;

@SpringBootTest(classes = PalServerApplication.class)
class PalServerApplicationTests {
    @Autowired
    DifyMessageRepository dao;

    @Test
    void contextLoads() {

    }

}
