package com.yupi.yupiaiagent.Tools;


import cn.hutool.core.io.FileUtil;
import cn.hutool.core.io.IORuntimeException;
import com.yupi.yupiaiagent.Constant.FileConstant;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

@Component
public class FileTools {

    private final String FILE_DIR = FileConstant.FILE_SAVE_DIR + "/file";

    @Tool
    public String readFile(@ToolParam(description = "读取文件的名称") String fileName){
        String filePath = FILE_DIR + "/" + fileName;
        try {
            return  FileUtil.readUtf8String(filePath);
        } catch (IORuntimeException e) {
            return "读取文件失败" + e.getMessage();
        }
    }


    public String writeFile(@ToolParam(description = "写入文件的名称") String fileName,
                            @ToolParam(description = "写入文件的内容") String content){
        String filePath = FILE_DIR + "/" + fileName;
        try {
            FileUtil.writeUtf8String(content, filePath);
            return "写入文件成功" + filePath;
        } catch (IORuntimeException e) {
            return "写入文件失败" + e.getMessage();
        }
    }
}
