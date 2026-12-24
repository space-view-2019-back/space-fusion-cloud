# 数据库变更说明归档目录

每次 commit 后，`.githooks/post-commit` 会把 `md/db-change/` 下已提交的变更说明文档
移入本目录，并以 `<日期> - <commit title>.md` 命名。
