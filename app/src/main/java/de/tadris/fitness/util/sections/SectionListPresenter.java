/*
 * Copyright (c) 2026 Jannis Scheibe <jannis@tadris.de>
 *
 * This file is part of FitoTrack
 *
 * FitoTrack is free software: you can redistribute it and/or modify
 *     it under the terms of the GNU General Public License as published by
 *     the Free Software Foundation, either version 3 of the License, or
 *     (at your option) any later version.
 *
 *     FitoTrack is distributed in the hope that it will be useful,
 *     but WITHOUT ANY WARRANTY; without even the implied warranty of
 *     MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *     GNU General Public License for more details.
 *
 *     You should have received a copy of the GNU General Public License
 *     along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package de.tadris.fitness.util.sections;

import java.util.ArrayList;
import java.util.List;

public class SectionListPresenter implements SectionListContract.IListViewListener {
    private SectionListModel listModel;
    private SectionListContract.IListView view;
    private DistanceTranslator translator;
    private List<SectionListModel.SectionCriterion> availableCriteria;

    public SectionListPresenter(SectionListContract.IListView view, SectionListModel model) {
        this.listModel = model;
        this.view = view;
        translator = new DistanceTranslator(view.getDistanceUnitUtils(), model);

        availableCriteria = new ArrayList<>();
        availableCriteria.add(SectionListModel.SectionCriterion.DISTANCE);
        availableCriteria.add(SectionListModel.SectionCriterion.TIME);
        availableCriteria.add(SectionListModel.SectionCriterion.ASCENT);
        availableCriteria.add(SectionListModel.SectionCriterion.DESCENT);
        if (model.hasIntervalData()) {
            availableCriteria.add(SectionListModel.SectionCriterion.INTERVALS);
        }

        view.subscribe(this);
        loadDefaults();

        // Build localized names in the same order as availableCriteria
        List<String> allNames = view.getLocalizedTypeNames();
        List<String> availableNames = new ArrayList<>();
        for (SectionListModel.SectionCriterion c : availableCriteria) {
            availableNames.add(allNames.get(c.getId()));
        }
        view.setSectionTypes(availableNames);
    }

    private void loadDefaults() {
        double length = 0;
        int uid = listModel.getSelectedUnitID();
        switch(listModel.getCriterion()) {
            case TIME:
            case INTERVALS:
                listModel.setUnits(translator.timeUnits());
                length = translator.getDefaultValueForTime(uid);
                length = translator.getNormalizedLength(listModel.getCriterion(), uid, length);
                break;
            case DISTANCE:
            case ASCENT:
            case DESCENT:
                listModel.setUnits(translator.distanceUnits());
                length = translator.getDefaultValueForDistance(uid);
                length = translator.getNormalizedLength(listModel.getCriterion(), uid, length);
                break;
        }
        listModel.setSectionLength(length);

        view.setSectionInputControlsVisible(listModel.getCriterion() != SectionListModel.SectionCriterion.INTERVALS);
    }

    @Override
    public void displayPaceToggled() {
        listModel.setPaceToggle(!listModel.getPaceToggle());
        view.displaySections(listModel.getSectionList(), listModel.getPaceToggle(), listModel.getCriterion());
    }

    @Override
    public void sectionLengthChanged(double length) {
        double actualLength = translator.getNormalizedLength(listModel.getCriterion(), listModel.getSelectedUnitID(), length);
        listModel.setSectionLength(actualLength);
        view.displaySections(listModel.getSectionList(), listModel.getPaceToggle(), listModel.getCriterion());
    }

    @Override
    public void sectionUnitChanged(int selectedUnitID) {
        listModel.setSelectedUnitID(selectedUnitID);
        switch (listModel.getCriterion()) {
            case TIME:
            case INTERVALS:
                double timeVal = translator.getDefaultValueForTime(selectedUnitID);
                timeVal = translator.getNormalizedLength(listModel.getCriterion(), selectedUnitID, timeVal);
                listModel.setSectionLength(timeVal);
                break;
            case DISTANCE:
            case ASCENT:
            case DESCENT:
                double distVal = translator.getDefaultValueForDistance(selectedUnitID);
                distVal = translator.getNormalizedLength(listModel.getCriterion(), selectedUnitID, distVal);
                listModel.setSectionLength(distVal);
                break;
        }
        view.setSectionLengthEditText(translator.getDisplayLength(listModel.getCriterion(), listModel.getSelectedUnitID(), listModel.getSectionLength()));
    }

    @Override
    public void sectionCriterionChanged(int position) {
        if(position > availableCriteria.size() || position < 0) {
            return;
        }
        SectionListModel.SectionCriterion criterion = availableCriteria.get(position);

        listModel.setCriterion(criterion);
        view.setSectionInputControlsVisible(true);

        switch (criterion) {
            case INTERVALS:
                view.setSectionInputControlsVisible(false);
            case TIME:
                listModel.setUnits(translator.timeUnits());
                listModel.setSelectedUnitID(1); // default: min
                break;
            case DISTANCE:
                listModel.setUnits(translator.distanceUnits());
                listModel.setSelectedUnitID(0); // default: km / miles
                break;
            case ASCENT:
            case DESCENT:
                listModel.setUnits(translator.distanceUnits());
                listModel.setSelectedUnitID(1); // default : m
                break;
        }
        view.setUnits(listModel.getUnits());
        view.setSelectedUnit(listModel.getSelectedUnitID());
        view.setSelectedUnitColumnHeader(listModel.getCriterion());
    }
}