package fun.myia.pal.server.controller;

import fun.myia.pal.server.dto.ChildInfoView;
import fun.myia.pal.server.entity.AsrResult;
import fun.myia.pal.server.service.ChildInfoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/task")
@Tag(name = "Task API", description = "手动触发任务执行")
public class TaskController {

}
