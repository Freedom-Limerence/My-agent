    package com.yupi.yupiaiagent.Tools;

    import cn.hutool.http.HttpUtil;
    import cn.hutool.json.*;
    import org.springframework.ai.tool.annotation.Tool;
    import org.springframework.ai.tool.annotation.ToolParam;
    import org.springframework.stereotype.Component;

    import java.util.HashMap;
    import java.util.List;
    import java.util.Map;
    import java.util.stream.Collectors;


    public class SeachWebTool {

        private static final String SEARCH_API_URL = "https://www.searchapi.io/api/v1/search";

        private final String apiKey;
        public SeachWebTool(String apiKey) {
            this.apiKey = apiKey;
        }
        @Tool(description = "Search for information from baidu search engine")
        public String seachWeb(@ToolParam(description = "Search query") String query){
            //首先去封装调用API的request参数
            HashMap<String, Object> hashMap = new HashMap<>();
            hashMap.put("q",query);
            hashMap.put("api_key",apiKey);
            hashMap.put("engine","baidu");

            try {
                //接下来就是调用我们使用的searchAPI接口，并且把封装好的request参数传入
                //这里我们使用hutool的HTTP工具类
                //最终获取到我们需要的相应结果response
                String response = HttpUtil.get(SEARCH_API_URL, hashMap);
                //之后我们把获取到的reponse转化为jsonObj对象
                JSONObject jsonObject = JSONUtil.parseObj(response);
                //我们只需要保留organic_results字段的内容，其他的内容我们都不需要了
                JSONArray organicResults = jsonObject.getJSONArray("organic_results");
                //并且只需要取前五条
                List<Object> objects = organicResults.subList(0, 5);
                //拼接最后的搜索结果为字符串
                String result = objects.stream().map(obj -> {
                    JSONObject jsonObject1 = (JSONObject) obj;
                    return jsonObject1.toString();
                }).collect(Collectors.joining(","));
                return result;
            } catch (Exception e) {
                return "Error: 百度搜索失败 " + e.getMessage();
            }

        }
    }
