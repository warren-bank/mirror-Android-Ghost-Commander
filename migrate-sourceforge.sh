#!/usr/bin/env bash

# https://sourceforge.net/projects/win32svn/files/1.8.17/apache24/svn-win32-1.8.17-ap24.zip/download
PATH="${PATH}:/c/PortableApps/win32svn/1.8.17-apache24/bin"

PROJECT='ghostcommander'
GIT_DIR="${PROJECT}-git"

git svn init "https://svn.code.sf.net/p/${PROJECT}/svn/" --no-metadata "${GIT_DIR}"
cd "${GIT_DIR}"
git svn fetch --all
