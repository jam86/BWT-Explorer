# BWT Explorer

A GUI for exploring the effects that changing the alphabet ordering has on the Burrows-Wheeler Transform (BWT)

[![DOI](https://zenodo.org/badge/DOI/10.5281/zenodo.10401105.svg)](https://doi.org/10.5281/zenodo.10401105)

## Running the program

The program is distributed as a collection of Java jar files and depends on Java 11+. The main executable is `BWT-GUI.jar`.
The dependencies required to run on Linux, Mac, and Windows are distributed along with the program.

Run with `java -jar /path/to/BWT-GUI.jar`.

## Citing

Cite this software as:
> Lily Major, Dave Davies, Amanda Clare, Jacqueline W. Daykin, Benjamin Mora, and Christine Zarges. 2024. A visualization tool to explore alphabet orderings for the Burrows-Wheeler transform. (February 2024). DOI:10.48550/arXiv.2402.17005

[https://arxiv.org/abs/2402.17005](https://arxiv.org/abs/2402.17005)

## Documentation

### Loading texts

File &rarr; Load text

Data may be loaded from files with less than 255 unique bytes. If a file with too many unique bytes is loaded, when creating a BWT an error is shown.

Selecting *As bytes* will load the chosen file as a stream of bytes. Encodings other than ASCII may use multi-byte characters which will be split into their individual bytes.

Selecting *From FASTA* will allow choosing a FASTA formatted nucleotide or protein file, including those which are gzip compressed. Only one sequence from the FASTA file may be loaded at once and can be selected between once the file is loaded.

![loading-fasta](doc/loading-fasta.png)

### Importing and exporting data

File &rarr; {Import, Export, Export with transform cache}

The state of the GUI can be imported and exported to facilitate data sharing. When exported, the name of each transform, the alphabet ordering used, order of each transform in the GUI, and highlighted rows are saved. When *Export with transform cache* is selected, the BWT output for each transform is also saved rather than calculated on import. This affects the time to import the data but may increase the size of the exported file.

### Working with BWTs

Each transform is shown as a grid of characters. The final column of characters (the BWT) is always shown and is highlighted in blue. If the text contains non-printable characters, their hex value will be shown instead.

Buttons for working with the transform are shown below the grid of characters. Surrounding this is a box which shows the name of the transform. A right-click in this box or on the name of the transform will show a menu for changing the transform window position, renaming, deleting, and moving the transform.

Below this, the alphabet ordering is shown. Information about the transform is further shown: the end marker used, the size of the original text in bytes, the size of a run-length encoded BWT string using this transforms alphabet ordering, the number of runs in the BWT (*r*), and the row in the BWT where the original text is. Hovering over a character in the grid for a transform displays the coordinates of that character in the bottom left of the GUI window.

#### Adding transforms

Edit &rarr; New transform

When added, the new transform will have the default alphabet ordering of ASCII and will appear on the right of all other transforms currently displayed.

![ascii-transform](doc/ascii-transform.png)

Edit &rarr; Add exhaustive orderings

If the alphabet size is small (<~5), it may be useful to consider all possible alphabet orderings. Selecting *Add exhaustive orderings* will create a transform for all possible alphabet orderings. This may take a long time if the alphabet size is large and likely will not finish.

#### Changing alphabet orderings

Pressing *Alphabet:* below a transform will show a window for changing the alphabet ordering for that transform.

![change-alphabet](doc/change-alphabet.png)

A preset ordering can be chosen from the drop-down or manually edited as comma separated. Any non-printable characters should be written as their hex value preceded with `0x`. Only one transform with the same alphabet ordering can be displayed at once.

#### Changing the transform window size

Edit &rarr; Change grid size

A new size for the grid can be entered. There will be a slight increase in memory use with larger grid sizes.

#### Moving the transform window

Right click on the transform name &rarr; {Change window x position, Change window y position}

The window may also be manipulated by using the buttons below the grid. Selecting *Go to the next run of characters in the last column* or *Go to the previous run of characters in the last column* will move the window until the top of a new run is found in either direction.

#### Renaming transforms

Right click on the transform name &rarr; Rename transform

#### Deleting transforms

Right click on the transform name &rarr; Delete transform

#### Marking rows

Double clicking on a row in a transform will highlight it. A further double click will remove the highlighting from the row.

![highlighted](doc/highlighted.png)

For each highlighted row, buttons are shown for moving the transform window to that row or where that row appears in all transforms.

#### Searching for prefixes

Pressing *Find locations of a specified prefix* below the grid will add a search box. Pressing *First prefix location* will move the transform window to show the first occurrence of the searched for text in the grid. Similarly pressing *Final prefix location* will move the transform window to the last occurrence.

Any non-printable characters can be searched for by using their hex code. Occurrences of `0x` followed by 2 characters will be replaced by the character corresponding to that hex code when searching.

#### Sorting transforms

Edit &rarr; Order transforms

The transforms may be sorted by name, ordering, and number of runs.

Right click on the transform name &rarr; Move

Individual transforms may be moved to the front or back of the list of transforms. They may also be moved a single transform left or right.
