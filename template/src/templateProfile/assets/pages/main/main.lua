-- Baseline Profile capture sample page.
-- This project is only packaged into the template's nonMinifiedRelease
-- variant (see template/build.gradle.kts), so it never ships in the release
-- template. It intentionally uses the common FusionApp page shape
-- (require/import + loadlayout + click callback) so profile collection runs the
-- real startup path: FusionActivity, ConfigJsonBase64, StorageLoader, LuaState
-- and loadlayout, then the view tree creation and a click interaction.
require "import"
import "android.widget.*"
import "android.view.*"

local list = {
  LinearLayout;
  id = "itemList";
  layout_width = "fill_parent";
  layout_height = "wrap_content";
  orientation = "vertical"
}
for i = 1, 12 do
  list[#list + 1] = {
    TextView;
    text = "Item " .. i;
    textSize = "14sp";
    textColor = "#FF333333";
    padding = "6dp"
  }
end

local page = {
  LinearLayout;
  layout_width = "fill_parent";
  layout_height = "fill_parent";
  orientation = "vertical";
  padding = "16dp";
  background = "#FFF7FAFF";
  {
    TextView;
    id = "title";
    text = "ProfileReady";
    textSize = "24sp";
    textColor = "#FF23405C"
  };
  {
    TextView;
    id = "status";
    text = "状态：就绪";
    textSize = "15sp";
    textColor = "#FF66788A";
    layout_marginTop = "8dp"
  };
  {
    ScrollView;
    layout_width = "fill_parent";
    layout_height = "0dp";
    layout_weight = 1;
    layout_marginTop = "8dp";
    list
  };
  {
    Button;
    id = "toggle";
    text = "切换";
    layout_width = "fill_parent";
    layout_height = "wrap_content";
    layout_marginTop = "8dp";
    onClick = function(v)
      status.setText("状态：已点击")
    end
  }
}

activity.setContentView(loadlayout(page))
