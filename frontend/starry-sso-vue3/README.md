# starry-vue3

This template should help get you started developing with Vue 3 in Vite.

## Recommended IDE Setup

[VS Code](https://code.visualstudio.com/) + [Vue (Official)](https://marketplace.visualstudio.com/items?itemName=Vue.volar) (and disable Vetur).

## Recommended Browser Setup

- Chromium-based browsers (Chrome, Edge, Brave, etc.):
  - [Vue.js devtools](https://chromewebstore.google.com/detail/vuejs-devtools/nhdogjmejiglipccpnnnanhbledajbpd)
  - [Turn on Custom Object Formatter in Chrome DevTools](http://bit.ly/object-formatters)
- Firefox:
  - [Vue.js devtools](https://addons.mozilla.org/en-US/firefox/addon/vue-js-devtools/)
  - [Turn on Custom Object Formatter in Firefox DevTools](https://fxdx.dev/firefox-devtools-custom-object-formatters/)

## Customize configuration

See [Vite Configuration Reference](https://vite.dev/config/).

## Project Setup

```sh
npm install
```

### Compile and Hot-Reload for Development

```sh
npm run dev
```

### Compile and Minify for Production

```sh
npm run build
```

### Run End-to-End Tests with [Playwright](https://playwright.dev)

```sh
# Install browsers for the first run
npx playwright install

# When testing on CI, must build the project first
npm run build

# Runs the end-to-end tests
npm run test:e2e
# Runs the tests only on Chromium
npm run test:e2e -- --project=chromium
# Runs the tests of a specific file
npm run test:e2e -- tests/example.spec.ts
# Runs the tests in debug mode
npm run test:e2e -- --debug
```

### Lint with [ESLint](https://eslint.org/)

```sh
npm run lint
```

## 项目说明 
基于Vue3和Element Plus研发的后台管理系统

### 1. 目录结构说明 
* public  
第三方默认的资源(css、图片等)
* src  
  * assets  
  自定义的资源(css、图片等)
  * components  
  自定义组件
  * directives  
  自定义指令
  * router  
  菜单路由
  * store  
  基于vuex的全局状态管理
  * util  
  自定义js工具库
  * views  
  自定义页面
* .env, .env.development, .env.production  
系统环境参数
* vue.config.js  
配置与后端交互的跨域代理

### 2. 自定义组件 
基于Element Plus的常用组件进行系统级整合

#### 全局布局组件：components/AdminLayout.vue 
定义页面整体的布局、AJAX登录和登出、左侧菜单树的数据加载等

#### 系统菜单分组组件：components/MenuGroup.vue 
定义左侧菜单树的页面渲染逻辑

#### 分页表格组件：components/PaginationTable.vue 
对表格组件和分页组件进行整合

#### 图标选择器组件：components/IconSelector.vue 
支持快速选择图标

### 3. 自定义指令 
#### v-hasAllFunctions与v-hasAnyFunctions，判断当前用户是否拥有指定的权限功能 
```html
<!--是否同时拥有admin_menu_operation与admin_menutree_load_for_all_user这两种功能权限-->
<div v-hasAllFunctions="['admin_menu_operation', 'admin_menutree_load_for_all_user']" v-show="false">
    当前角色满足：v-hasAllFunctions="['admin_menu_operation', 'admin_menutree_load_for_all_user']"
</div>

<!--是否拥有admin_menu_operation与admin_menutree_load_for_all_user中任意一个功能权限-->
<div v-hasAnyFunctions="['admin_menu_operation', 'admin_menutree_load_for_all_user']" v-show="false">
    当前角色满足：v-hasAnyFunctions="['admin_menu_operation', 'admin_menutree_load_for_all_user']"
</div>
```
> 建议同时加入v-show="false"，让页面在初始渲染时不显示html标签

### 4. 生产环境部署（使用Nginx作为反向代理）
* 执行以下命令，将会在本工程内生成名为“dist”的目录
```shell
npm run build
```
* 把整个dist目录拷贝到nginx的主目录下
* 修改nginx主目录下的配置文件conf/nginx.conf，配置以下内容：
```text
server {
    listen       80;
    server_name  localhost;
    
    location / {
        # 配置nginx指向的根目录为dist
        root   dist;
        index  index.html index.htm;
        try_files $uri $uri/ /index.html;
    }
    
    # 配置反向代理
    location /api/auth/ {
        proxy_pass  http://localhost:8080/;
    }
}
```
* 启动nginx
* 访问http://localhost/login进行登录

