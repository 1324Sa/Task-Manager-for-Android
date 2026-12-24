"""Browser test of the app interface. Needs: pip install playwright && playwright install chromium"""
from pathlib import Path
from playwright.sync_api import sync_playwright

PAGE = (Path(__file__).resolve().parent.parent / "app/assets/index.html").as_uri()

with sync_playwright() as p:
    browser = p.chromium.launch()
    page = browser.new_page(viewport={"width": 390, "height": 780})
    errors = []
    page.on("pageerror", lambda e: errors.append(str(e)))
    page.goto(PAGE)
    for _ in range(59):
        page.click("#more")
    page.evaluate("""drafts.forEach((d, i) => {
        d.name = 'Task ' + (i + 1); d.date = '2030-01-01';
        d.time = String(i % 24).padStart(2, '0') + ':00'; }); renderForms()""")
    page.click("#submit")
    assert page.evaluate("tasks.length") == 60
    page.click("nav [data-tab=pdf]")
    assert page.inner_text("#make") == "Create PDF (60 tasks)"
    assert not errors, errors
    browser.close()
print("OK")
