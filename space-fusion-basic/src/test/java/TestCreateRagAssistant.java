import com.sf.basic.SpaceFusionBasicApplication;
import com.sf.basic.model.entity.SUser;
import com.sf.basic.service.feign.SpaceFusionOfficePlatformFeignService;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.dto.rag.AddNewRagAssistantDTO;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@SpringBootTest(classes = SpaceFusionBasicApplication.class)
public class TestCreateRagAssistant {

    @Autowired
    private SpaceFusionOfficePlatformFeignService spaceFusionOfficePlatformFeignService;


    @Test
    public void testOne(){
        List<SUser> addUsers = new ArrayList<>();
        SUser user = new SUser();
        user.setId(1555462090354814970L);
        user.setNickname("王欢");
        addUsers.add(user);
        try {
            // addUsers转换成List map
            List<AddNewRagAssistantDTO> list = addUsers.stream().map(item -> {
                AddNewRagAssistantDTO addNewRagAssistantDTO = new AddNewRagAssistantDTO();
                addNewRagAssistantDTO.setName(item.getNickname());
                addNewRagAssistantDTO.setUserId(item.getId());
                return addNewRagAssistantDTO;
            }).collect(Collectors.toList());
            // 调用远程接口新增助手
            CommonResponse<?> commonResponse = spaceFusionOfficePlatformFeignService.addNewRagAssistantList(list);
            System.out.println();
        } catch (Exception e) {
            log.error("调用远程接口新增助手失败", e);
        }
    }
}
