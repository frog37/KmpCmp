const { chromium } = require('playwright');

(async () => {
    const browser = await chromium.launch({ headless: false });
    const context = await browser.newContext();
    const page = await context.newPage();

    // 收集控制台日志
    page.on('console', msg => {
        const type = msg.type();
        const text = msg.text();
        if (text.includes('Button clicked') || text.includes('Insert') || text.includes('Refresh') || text.includes('Cleared') || text.includes('Save') || text.includes('Error') || text.includes('blank')) {
            console.log(`[BROWSER ${type.toUpperCase()}] ${text}`);
        }
    });

    page.on('pageerror', err => {
        console.log(`[BROWSER ERROR] ${err.message}`);
    });

    await page.goto('http://localhost:8081/');

    // 等待页面加载完成（等待Loading消失）
    await page.waitForTimeout(3000);

    // 查找输入框和按钮
    const nameInput = page.locator('input').first();
    const ageInput = page.locator('input').nth(1);
    const button = page.locator('button:has-text("添加用户")');

    // 第一次输入和点击
    console.log('=== First input ===');
    await nameInput.fill('张三');
    await ageInput.fill('20');
    await button.click();
    await page.waitForTimeout(1000);

    // 第二次输入和点击
    console.log('=== Second input ===');
    await nameInput.fill('李四');
    await ageInput.fill('25');
    await button.click();
    await page.waitForTimeout(1000);

    // 第三次输入和点击
    console.log('=== Third input ===');
    await nameInput.fill('王五');
    await ageInput.fill('30');
    await button.click();
    await page.waitForTimeout(1000);

    console.log('Test completed, closing browser in 3 seconds...');
    await page.waitForTimeout(3000);
    await browser.close();
})();
